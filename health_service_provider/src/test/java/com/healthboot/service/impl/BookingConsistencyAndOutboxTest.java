package com.healthboot.service.impl;

import com.github.pagehelper.Page;
import com.healthboot.ai.AiEnvConfig;
import com.healthboot.booking.BookingDelayQueueHelper;
import com.healthboot.booking.BookingInventoryGuard;
import com.healthboot.dao.OrderDao;
import com.healthboot.dao.OrderSettingDao;
import com.healthboot.dao.OutboxEventDao;
import com.healthboot.dao.StockReconcileLogDao;
import com.healthboot.dto.StockReconcileReportDto;
import com.healthboot.entity.Result;
import com.healthboot.pojo.Order;
import com.healthboot.pojo.OrderSetting;
import com.healthboot.pojo.OutboxEvent;
import com.healthboot.pojo.StockReconcileLog;
import com.healthboot.utils.DateUtils;
import org.junit.Assert;
import org.junit.Test;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Phase V3-2 综合并发与最终一致性测试：
 * 1. Redis/MySQL 库存漂移自动检测与自愈（BookingStockReconcilerService）；
 * 2. 同订单 32 线程并发取消 -> 严格仅成功 1 次、库存仅回补 1 次、Outbox 仅记录 1 条；
 * 3. Transactional Outbox 故障注入指数退避重试直至 100% 投递成功 + 超过最大次数进死信 DEAD；
 * 4. Redis ZSET + Lua 延迟队列多消费者零重复拉取与超时自动释放号源。
 */
public class BookingConsistencyAndOutboxTest {

    @Test
    public void testStockReconcilerDetectsAndHealsRedisAndDbDrift() throws Exception {
        JedisPool pool = connectLocalRedisIfAvailable();
        Date targetDate = futureDate(3);
        String targetDateStr = DateUtils.parseDate2String(targetDate);

        // 故意制造双重漂移：容量 20，真实有效订单仅 4 条，但 t_ordersetting.reservations 错成 9，Redis 错成 2
        final OrderSetting setting = new OrderSetting();
        setting.setOrderDate(targetDate);
        setting.setNumber(20);
        setting.setReservations(9);

        final List<StockReconcileLog> auditLogs = new ArrayList<>();

        BookingStockReconcilerService reconciler = new BookingStockReconcilerService();
        reconciler.setJedisPool(pool);
        reconciler.setOrderSettingDao(new BaseOrderSettingDao() {
            @Override
            public List<OrderSetting> findByDateRange(Date startDate, Date endDate) {
                return Collections.singletonList(setting);
            }

            @Override
            public OrderSetting findByOrderDate(Date date) {
                return setting;
            }

            @Override
            public void editReservationsByOrderDate(OrderSetting orderSetting) {
                setting.setReservations(orderSetting.getReservations());
            }
        });
        reconciler.setOrderDao(new BaseOrderDao() {
            @Override
            public int countActiveOrdersByDate(Date orderDate) {
                return 4;
            }
        });
        reconciler.setStockReconcileLogDao(new StockReconcileLogDao() {
            @Override
            public int insert(StockReconcileLog log) {
                auditLogs.add(log);
                return 1;
            }

            @Override
            public List<StockReconcileLog> findRecent(int limit) {
                return auditLogs;
            }
        });

        try {
            if (pool != null) {
                new BookingInventoryGuard(pool).syncStock(targetDateStr, 2);
            }
            StockReconcileReportDto report = reconciler.reconcileRange(7, true);
            Assert.assertEquals(1, report.getScannedDates());
            Assert.assertEquals(1, report.getDriftCount());
            Assert.assertEquals(1, report.getRepairedCount());
            Assert.assertEquals(1, report.getDbDriftCount());
            Assert.assertEquals("DB reservations 应被自愈校准为 4", 4, setting.getReservations());
            Assert.assertEquals(1, auditLogs.size());
            Assert.assertEquals(Integer.valueOf(1), auditLogs.get(0).getRepaired());

            if (pool != null) {
                Assert.assertEquals(1, report.getRedisDriftCount());
                Integer healedRedis = new BookingInventoryGuard(pool).getCachedStock(targetDateStr);
                Assert.assertEquals("Redis 剩余库存应被自愈校准为 20 - 4 = 16", Integer.valueOf(16), healedRedis);
            }
            System.out.println("[V3-2 Stock Reconcile] date=" + targetDateStr
                    + ", dbBefore=9->after=" + setting.getReservations()
                    + ", redisAfter=" + (pool == null ? "N/A" : new BookingInventoryGuard(pool).getCachedStock(targetDateStr))
                    + ", repaired=" + report.getRepairedCount());
        } finally {
            if (pool != null) {
                try (Jedis j = pool.getResource()) {
                    j.del(BookingInventoryGuard.stockKey(targetDateStr));
                } catch (Exception ignored) {
                }
                pool.close();
            }
        }
    }

    @Test
    public void testConcurrentCancel32ThreadsOnlyReleasesStockOnce() throws Exception {
        JedisPool pool = connectLocalRedisIfAvailable();
        final Date orderDate = futureDate(5);
        final String orderDateStr = DateUtils.parseDate2String(orderDate);
        final int orderId = 59001;
        final int memberId = 82;

        final AtomicReference<String> orderStatus = new AtomicReference<>(Order.ORDERSTATUS_NO);
        final AtomicInteger decStockInvocations = new AtomicInteger(0);
        final AtomicInteger dbReservations = new AtomicInteger(5);
        final List<OutboxEvent> recordedOutbox = new CopyOnWriteArrayList<>();

        OutboxEventRelayService outboxService = new OutboxEventRelayService();
        outboxService.setOutboxEventDao(new InMemoryOutboxDao(recordedOutbox));

        final OrderServiceImpl orderService = new OrderServiceImpl();
        orderService.setJedisPool(pool);
        orderService.setOutboxEventRelayService(outboxService);
        orderService.setOrderDao(new BaseOrderDao() {
            @Override
            public Order findByIdForMember(Integer oid, Integer mid) {
                Order o = new Order();
                o.setId(oid);
                o.setMemberId(mid);
                o.setOrderDate(orderDate);
                o.setOrderStatus(orderStatus.get());
                return o;
            }

            @Override
            public int cancelById(Integer oid, Date cancelTime, String cancelReason) {
                return orderStatus.compareAndSet(Order.ORDERSTATUS_NO, "已取消") ? 1 : 0;
            }
        });
        orderService.setOrderSettingDao(new BaseOrderSettingDao() {
            @Override
            public int decReservationsByOrderDate(Date date) {
                decStockInvocations.incrementAndGet();
                return dbReservations.decrementAndGet() >= 0 ? 1 : 0;
            }

            @Override
            public OrderSetting findByOrderDate(Date date) {
                OrderSetting s = new OrderSetting();
                s.setOrderDate(orderDate);
                s.setNumber(20);
                s.setReservations(dbReservations.get());
                return s;
            }
        });

        try {
            if (pool != null) {
                new BookingInventoryGuard(pool).syncStock(orderDateStr, 15);
            }

            int threads = 32;
            ExecutorService exec = Executors.newFixedThreadPool(threads);
            final CountDownLatch start = new CountDownLatch(1);
            final CountDownLatch done = new CountDownLatch(threads);
            final AtomicInteger successCount = new AtomicInteger(0);
            final AtomicInteger rejectedCount = new AtomicInteger(0);

            for (int i = 0; i < threads; i++) {
                exec.submit(() -> {
                    try {
                        start.await();
                        Result res = orderService.cancel(memberId, orderId, "并发重复取消测试");
                        if (res != null && res.isFlag()) {
                            successCount.incrementAndGet();
                        } else {
                            rejectedCount.incrementAndGet();
                        }
                    } catch (Exception ignored) {
                    } finally {
                        done.countDown();
                    }
                });
            }
            start.countDown();
            Assert.assertTrue(done.await(10, TimeUnit.SECONDS));
            exec.shutdownNow();

            System.out.println("[V3-2 Concurrent Cancel 32T] success=" + successCount.get()
                    + ", rejected=" + rejectedCount.get()
                    + ", decStockInvocations=" + decStockInvocations.get()
                    + ", outboxEvents=" + recordedOutbox.size());

            Assert.assertEquals("32 线程并发取消同一订单应仅成功 1 次", 1, successCount.get());
            Assert.assertEquals(31, rejectedCount.get());
            Assert.assertEquals("库存仅允许回补 1 次", 1, decStockInvocations.get());
            Assert.assertEquals(4, dbReservations.get());
            Assert.assertEquals("Outbox 幂等事件仅应写入 1 条", 1, recordedOutbox.size());
            Assert.assertEquals("ORDER_CANCELLED:" + orderId, recordedOutbox.get(0).getEventKey());
            if (pool != null) {
                Assert.assertEquals(Integer.valueOf(16), new BookingInventoryGuard(pool).getCachedStock(orderDateStr));
            }
        } finally {
            if (pool != null) {
                try (Jedis j = pool.getResource()) {
                    j.del(BookingInventoryGuard.stockKey(orderDateStr), "ORDER:OP:LOCK:" + orderId);
                } catch (Exception ignored) {
                }
                pool.close();
            }
        }
    }

    @Test
    public void testOutboxEventRelayExponentialBackoffAndDeadLetter() {
        List<OutboxEvent> store = new CopyOnWriteArrayList<>();
        InMemoryOutboxDao dao = new InMemoryOutboxDao(store);

        OutboxEventRelayService relay = new OutboxEventRelayService();
        relay.setOutboxEventDao(dao);

        // 事件 A：前 2 次投递故障，第 3 次成功
        relay.recordEvent("ORDER_CREATED:1001", "ORDER", "1001", "ORDER_CREATED", Collections.singletonMap("orderId", 1001));
        // 幂等重复写入应被忽略
        relay.recordEvent("ORDER_CREATED:1001", "ORDER", "1001", "ORDER_CREATED", Collections.singletonMap("orderId", 1001));
        Assert.assertEquals(1, store.size());

        // 事件 B：永久失败（maxRetries=3 -> DEAD）
        relay.recordEvent("ORDER_CREATED:9999", "ORDER", "9999", "ORDER_CREATED", Collections.singletonMap("orderId", 9999));
        store.get(1).setMaxRetries(3);

        final AtomicInteger attemptsA = new AtomicInteger(0);
        relay.setCustomDispatcher(event -> {
            if ("ORDER_CREATED:1001".equals(event.getEventKey())) {
                if (attemptsA.incrementAndGet() <= 2) {
                    throw new RuntimeException("simulated_smtp_timeout");
                }
                return;
            }
            throw new RuntimeException("permanent_downstream_reject");
        });

        long t0 = System.currentTimeMillis();
        // 第 1 轮：A 失败 -> RETRY(1, +5s), B 失败 -> RETRY(1, +5s)
        Assert.assertEquals(0, relay.relayDueEvents(new Date(t0), 10));
        Assert.assertEquals(OutboxEvent.STATUS_RETRY, store.get(0).getStatus());
        Assert.assertEquals(Integer.valueOf(1), store.get(0).getRetryCount());

        // 2 秒后尚未到达退避时间，不重复打下游
        Assert.assertEquals(0, relay.relayDueEvents(new Date(t0 + 2000L), 10));
        Assert.assertEquals(1, attemptsA.get());

        // 第 2 轮（+6s）：A 第 2 次失败 -> RETRY(2, +15s), B -> RETRY(2)
        Assert.assertEquals(0, relay.relayDueEvents(new Date(t0 + 6000L), 10));
        Assert.assertEquals(Integer.valueOf(2), store.get(0).getRetryCount());

        // 第 3 轮（+25s）：A 第 3 次投递成功 -> SENT，B 第 3 次耗尽重试 -> DEAD
        Assert.assertEquals(1, relay.relayDueEvents(new Date(t0 + 25000L), 10));
        Assert.assertEquals(OutboxEvent.STATUS_SENT, store.get(0).getStatus());
        Assert.assertEquals(OutboxEvent.STATUS_DEAD, store.get(1).getStatus());
        Assert.assertEquals(Integer.valueOf(3), store.get(1).getRetryCount());

        System.out.println("[V3-2 Outbox Relay] eventA=" + store.get(0).getStatus()
                + " (attempts=" + attemptsA.get() + "), eventB=" + store.get(1).getStatus()
                + " (retries=" + store.get(1).getRetryCount() + ")");
    }

    @Test
    public void testDelayQueueAtomicPollWithConcurrentConsumers() throws Exception {
        JedisPool pool = connectLocalRedisIfAvailable();
        if (pool == null) {
            System.out.println("[V3-2] Local Redis unavailable; skipping live Redis delay queue test.");
            return;
        }
        String testQueueKey = "ORDER:DELAY:TEST:" + UUID.randomUUID().toString().substring(0, 8);
        BookingDelayQueueHelper queue = new BookingDelayQueueHelper(pool, testQueueKey);
        try {
            long now = System.currentTimeMillis();
            queue.enqueue(7001, 82, now - 5000L);
            queue.enqueue(7002, 83, now - 1000L);
            queue.enqueue(7003, 84, now + 60000L); // 尚未到期

            int consumers = 8;
            ExecutorService exec = Executors.newFixedThreadPool(consumers);
            final CountDownLatch start = new CountDownLatch(1);
            final CountDownLatch done = new CountDownLatch(consumers);
            final List<String> consumed = new CopyOnWriteArrayList<>();

            for (int i = 0; i < consumers; i++) {
                exec.submit(() -> {
                    try {
                        start.await();
                        consumed.addAll(queue.pollDueItems(now, 10));
                    } catch (Exception ignored) {
                    } finally {
                        done.countDown();
                    }
                });
            }
            start.countDown();
            Assert.assertTrue(done.await(5, TimeUnit.SECONDS));
            exec.shutdownNow();

            Assert.assertEquals("2 个到期订单在 8 并发消费者下应合计恰好被消费 2 次", 2, consumed.size());
            Assert.assertTrue(consumed.contains("7001:82"));
            Assert.assertTrue(consumed.contains("7002:83"));
            Assert.assertEquals("未到期的 7003:84 应继续留在延迟队列中", 1L, queue.pendingCount());
        } finally {
            try (Jedis j = pool.getResource()) {
                j.del(testQueueKey);
            } catch (Exception ignored) {
            }
            pool.close();
        }
    }

    private Date futureDate(int plusDays) {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        cal.add(Calendar.DAY_OF_MONTH, plusDays);
        return cal.getTime();
    }

    private JedisPool connectLocalRedisIfAvailable() {
        int[] ports = new int[] {
                AiEnvConfig.getInt("HEALTH_REDIS_PORT", "spring.redis.port", 6380),
                6380,
                6379
        };
        String password = AiEnvConfig.get("HEALTH_REDIS_PASSWORD", "spring.redis.password", "123456");
        for (int port : ports) {
            JedisPoolConfig cfg = new JedisPoolConfig();
            cfg.setMaxTotal(64);
            JedisPool pool = new JedisPool(cfg, "127.0.0.1", port, 1500, password);
            try (Jedis j = pool.getResource()) {
                if ("PONG".equalsIgnoreCase(j.ping())) {
                    return pool;
                }
            } catch (Exception ignored) {
                pool.close();
            }
        }
        return null;
    }

    private static class InMemoryOutboxDao implements OutboxEventDao {
        private final List<OutboxEvent> store;
        private final AtomicLong idGen = new AtomicLong(1L);

        InMemoryOutboxDao(List<OutboxEvent> store) {
            this.store = store;
        }

        @Override
        public synchronized int insertIgnore(OutboxEvent event) {
            for (OutboxEvent e : store) {
                if (e.getEventKey().equals(event.getEventKey())) {
                    return 0;
                }
            }
            event.setId(idGen.getAndIncrement());
            store.add(event);
            return 1;
        }

        @Override
        public synchronized List<OutboxEvent> findDueEvents(Date now, int limit) {
            List<OutboxEvent> due = new ArrayList<>();
            for (OutboxEvent e : store) {
                if ((OutboxEvent.STATUS_NEW.equals(e.getStatus()) || OutboxEvent.STATUS_RETRY.equals(e.getStatus()))
                        && (e.getNextRetryTime() == null || !e.getNextRetryTime().after(now))) {
                    due.add(e);
                    if (due.size() >= limit) {
                        break;
                    }
                }
            }
            return due;
        }

        @Override
        public synchronized int claimForProcessing(Long id) {
            for (OutboxEvent e : store) {
                if (id.equals(e.getId()) && (OutboxEvent.STATUS_NEW.equals(e.getStatus()) || OutboxEvent.STATUS_RETRY.equals(e.getStatus()))) {
                    e.setStatus(OutboxEvent.STATUS_PROCESSING);
                    return 1;
                }
            }
            return 0;
        }

        @Override
        public synchronized int markSent(Long id, Date sentTime) {
            for (OutboxEvent e : store) {
                if (id.equals(e.getId())) {
                    e.setStatus(OutboxEvent.STATUS_SENT);
                    e.setSentTime(sentTime);
                    return 1;
                }
            }
            return 0;
        }

        @Override
        public synchronized int markRetry(Long id, int retryCount, Date nextRetryTime, String lastError) {
            for (OutboxEvent e : store) {
                if (id.equals(e.getId())) {
                    e.setStatus(OutboxEvent.STATUS_RETRY);
                    e.setRetryCount(retryCount);
                    e.setNextRetryTime(nextRetryTime);
                    e.setLastError(lastError);
                    return 1;
                }
            }
            return 0;
        }

        @Override
        public synchronized int markDead(Long id, int retryCount, String lastError) {
            for (OutboxEvent e : store) {
                if (id.equals(e.getId())) {
                    e.setStatus(OutboxEvent.STATUS_DEAD);
                    e.setRetryCount(retryCount);
                    e.setLastError(lastError);
                    return 1;
                }
            }
            return 0;
        }

        @Override
        public synchronized OutboxEvent findByEventKey(String eventKey) {
            for (OutboxEvent e : store) {
                if (eventKey.equals(e.getEventKey())) {
                    return e;
                }
            }
            return null;
        }
    }

    private abstract static class BaseOrderSettingDao implements OrderSettingDao {
        @Override public OrderSetting findCountByOrderDate(String orderDate) { return null; }
        @Override public void add(OrderSetting orderSetting) {}
        @Override public void undate(OrderSetting orderSetting) {}
        @Override public List<OrderSetting> getOrderSettingByMonth(Map<String, String> map) { return Collections.emptyList(); }
        @Override public OrderSetting findByOrderDate(Date date) { return null; }
        @Override public List<OrderSetting> findByDateRange(Date startDate, Date endDate) { return Collections.emptyList(); }
        @Override public void editReservationsByOrderDate(OrderSetting orderSetting) {}
        @Override public int incReservationsByOrderDate(Date date) { return 0; }
        @Override public int decReservationsByOrderDate(Date date) { return 0; }
    }

    private abstract static class BaseOrderDao implements OrderDao {
        @Override public void add(Order order) {}
        @Override public int updateAppointmentMeta(Integer orderId, String appointmentSlot, String appointmentCode) { return 1; }
        @Override public List<Order> findByCondition(Order order) { return Collections.emptyList(); }
        @Override public int countActiveOrders(Integer memberId, Date orderDate, Integer setmealId) { return 0; }
        @Override public int countActiveOrdersByDate(Date orderDate) { return 0; }
        @Override public List<Map<String, Object>> countSlotReservations(Date orderDate) { return Collections.emptyList(); }
        @Override public Map findById4Detail(Integer id) { return null; }
        @Override public Integer findOrderCountByDate(String date) { return 0; }
        @Override public Integer findOrderCountAfterDate(String date) { return 0; }
        @Override public Integer findVisitsCountByDate(String date) { return 0; }
        @Override public Integer findVisitsCountAfterDate(String date) { return 0; }
        @Override public List<Map> findHotSetmeal() { return Collections.emptyList(); }
        @Override public List<Order> findByMemberIdWithCondition(Integer memberId) { return Collections.emptyList(); }
        @Override public List<Order> findOrderById(Integer id) { return Collections.emptyList(); }
        @Override public List<Map> findAll4OrderAndSetmeal(Integer memberId) { return Collections.emptyList(); }
        @Override public List<Map> findSetmealByIdAndDate(Integer memberId, String startDate, String endDate, String setmealName) { return Collections.emptyList(); }
        @Override public List<Map> findSetmealByIdAndDateWithoutName(Integer memberId, String startDate, String endDate) { return Collections.emptyList(); }
        @Override public Map findAllDataByOrderId(Integer orderId) { return null; }
        @Override public Page findByPageAndCondition(String queryString, Date startDate, Date endDate, String queryOrderStatus, String queryOrderType, List<Integer> institutionIds) { return null; }
        @Override public Map findOrderById1(Integer id) { return null; }
        @Override public List<Integer> findSetmealIdsByOrderId(Integer id) { return Collections.emptyList(); }
        @Override public void delete(Integer id) {}
        @Override public void update(Order order) {}
        @Override public Order findOrderStatesById(Integer id) { return null; }
        @Override public void editStatus(Integer id) {}
        @Override public void editStatusTo(Integer id) {}
        @Override public Order findHealtMessageById(Integer id) { return null; }
        @Override public void update1(String orderStatus, Integer orderId) {}
        @Override public Page findLookedPage(String queryString, Date startDate, Date endDate, String queryOrderStatus, String queryOrderType, List<Integer> institutionIds) { return null; }
        @Override public List<Map> findCheckedOrderAndSetMeal(Integer memberId) { return Collections.emptyList(); }
        @Override public Order findByIdForMember(Integer orderId, Integer memberId) { return null; }
        @Override public int cancelById(Integer orderId, Date cancelTime, String cancelReason) { return 0; }
        @Override public int rescheduleById(Integer orderId, Integer memberId, Date newOrderDate, String reason) { return 0; }
        @Override public Map findDetailForMember(Integer memberId, Integer orderId) { return null; }
        @Override public List<Order> findUpcomingOrdersForReminder(Integer memberId, Date orderDate) { return Collections.emptyList(); }
        @Override public List<Map<String, Object>> countCancelReasonStats(String startDate, String endDate, Integer limit, List<Integer> institutionIds) { return Collections.emptyList(); }
    }
}
