# 社招 / 校招后端简历项目经历与高频面试深挖指南（V3.0 实测版）

> 本文档中引用的**每一项压测、故障注入、双模 Eval 与单元测试指标均来自本项目真实运行输出**，均可使用仓库脚本一键现场复现，面试被深挖时有真实代码与日志撑腰。

---

## 一、可直接写入简历的 STAR 项目描述模板

### 版本 A：标准一页简历精简版（约 380 字，适合校招 / 1–3 年后端）

**医疗 AI 治理与高并发体检预约报告管理系统（Spring Boot + Dubbo 3.2 + MySQL 8 + Redis 8）**  
**核心架构与后端开发**  
- **高并发预约防超卖与最终一致性闭环**：针对热点日期抢号场景，设计「一次性幂等令牌（Lua 原子消费）+ Redis+Lua 原子预扣 + MySQL 唯一索引与条件乐观锁（`reservations < number`）+ 异常自动回补」双层防线，并补齐 14 天定时库存对账自愈（`BookingStockReconcilerService`）、订单级分布式锁防并发取消多回补、Transactional Outbox 本地消息表（指数退避重试 + 死信隔离）与 Redis ZSET 延迟释放；压测中定位并根治了事务内嵌套借用 `JedisPool(maxTotal=8)` 引发的连接池耗尽死锁，重构为短借短还并调优连接池（Jedis 200 / HikariCP 50）。实测 160 并发（`N=20`、含 30 令牌重放 + 30 撞库）**QPS 404.88 req/s、P50 73.68 ms、P95 297.05 ms、严格 0 超卖 / 0 重复下单、Redis/MySQL 强一致**；32 线程并发取消同一订单仅成功 1 次且库存仅回补 1 次。
- **医疗 AI 治理平台、Hybrid RAG 与多模型熔断降级**：搭建 HTTP SSE 独立有界线程池流式架构（`/api/ai/chat/stream`），避免长推理拖垮 Dubbo 线程池；实现输入/输出双向医疗安全护栏（拦截确诊/处方剂量/停药红线与 Prompt 注入）、严格 JSON Schema 校验 + 最多 1 次自动纠错重试、BM25 + 语义向量 RRF 混合检索（防幻觉引用白名单校验）、Redis 多轮记忆脱敏压缩与受控只读 Tool Calling（写意图强制人工确认）；自研无锁原子状态机熔断器（`CLOSED/OPEN/HALF_OPEN`）与 Redis 每日 Token 预算闸门。主模型 503 故障注入实测 P50 延迟由 **264 ms 降至 1 ms（主节点冲击 -75%）**；60 题自动化双模 Eval 实测本地与真实 DeepSeek **通过率均 60/60（100%）**、Schema 与引用真实性 **100%（106 条核验引用 0 伪造）**，服务端输出护栏在真实模型上成功拦截改写 9 次越界回答（0 泄漏）。
- **微服务可观测性与医疗隐私合规加固**：通过 HTTP `OncePerRequestFilter` + Dubbo SPI `Filter` + SLF4J `MDC` 实现全链路 `X-Trace-Id` 透传并关联 `t_ai_call_log`（60/60 闭环）；接入 Actuator + Micrometer + Prometheus 暴露 AI TTFT/拦截率/熔断状态/预约防超卖/Outbox/HikariCP 指标并产出 Grafana 看板与告警规则；落地 MyBatis `AesGcmPiiTypeHandler`（AES-256-GCM 随机 IV 透明加解密）+ 域分离 HMAC-SHA256 盲索引（支持密文库精确查寻）与 `@SensitiveMask` 响应脱敏，全模块 39 个单元/集成测试全部通过。

---

### 版本 B：社招 / AI 应用工程后端展开版（按工程专题分块）

- **专题 1：高并发扣减与分布式一致性**
  - 核心源码：`BookingInventoryGuard.java`、`OrderServiceImpl.java`、`BookingStockReconcilerService.java`、`OutboxEventRelayService.java`、`BookingDelayQueueHelper.java`
  - 关键实测：160 并发（`N=20`）**0 超卖 / 0 少卖 / 0 重复订单**，**404.88 QPS**，P95 **297.05 ms**；32 线程并发取消同单仅回补 1 次库存；模拟 DB/Redis 双重漂移（`db=9 vs active=4, redis=2`）对账任务 100% 自动修复为 `db=4, redis=16`；Outbox 模拟下游超时 2 次后按 `5s -> 15s` 退避第 3 次成功送达（0 丢失），永久失败 3 次进 `DEAD`。
- **专题 2：LLM 容灾、医疗合规与 Hybrid RAG 评测闭环**
  - 核心源码：`LlmCircuitBreaker.java`、`LlmProviderRouter.java`、`AiTokenBudgetGuard.java`、`HybridVectorRetriever.java`、`KbRankerAndCitationVerifier.java`、`AiReadOnlyToolService.java`、`AiSessionMemoryHelper.java`
  - 关键实测：60 题双模 Eval（`local` P50 **31.45 ms** / `live` DeepSeek P50 **2060.35 ms**、P50 TTFT **2089 ms**、总耗时 65,090 tokens 约 **¥0.0881**），均达 **60/60（100%）通过**、口语症状 Hybrid RAG **4/4**、受控只读 Tool Calling **4/4**、Prompt 版本发布与单 `ACTIVE` 原子回滚。
- **专题 3：可观测性 + 医疗 PII 数据安全**
  - 核心源码：`TraceIdWebFilter.java`、`TraceIdDubboFilter.java`、`HealthMetricsRecorder.java`、`PiiCryptoHelper.java`、`AesGcmPiiTypeHandler.java`、`SensitiveMaskSerializer.java`
  - 关键实测：三节点（`81 / 82 / 84`）实时暴露 `/actuator/prometheus`，实测抓出 12 组核心业务与连接池指标序列；AES-256-GCM 密文防篡改校验 + 盲索引精确查询 + 历史明文兼容全通过。

---

## 二、后端面试官高频深挖 TOP 8 与标准应答要点

### Q1：Redis 预扣 + MySQL 落库，如果 MySQL 刚提交成功、JVM 突然 `kill -9`，或者回补 Redis 失败，出现库存漂移怎么办？
- **答法**：
  1. **防超卖底线在 MySQL**：即使 Redis 漂移偏大，第二道防线是 `UPDATE t_ordersetting SET reservations = reservations + 1 WHERE orderDate = ? AND number > 0 AND reservations < number`，数据库行锁 + 条件更新绝对兜底 **0 超卖**；如果 `affectedRows == 0`，代码会立刻 `guard.syncStock(orderDate, 0)` 反向修正 Redis。
  2. **防少卖靠定时对账自愈**：落地了 `BookingStockReconcilerService` 定时扫描未来 14 天，以 `t_order` 非取消有效订单数为最终事实源，依次校准 `t_ordersetting.reservations` 与 Redis `ORDER:STOCK:<date>`，所有漂移记录落库 `t_stock_reconcile_log` 并上报 Prometheus `booking_stock_reconcile_drift_total` 告警。

### Q2：你们高并发压测中遇到过什么真实线上级问题，怎么定位和解决的？
- **答法（真实踩坑经历，极加分）**：
  - 最初用 64 线程跑 160 并发预约压测时，出现大面积 Dubbo 50s 超时。排查发现 `OrderServiceImpl.submit()` 在进入 `@Transactional` 事务后先从默认 `JedisPool(maxTotal=8)` 借了一条长连接不还，事务内又调用 `BookingInventoryGuard` 再去借第二条连接，并发 > 8 时发生**嵌套借连接池死锁**。
  - **根治**：① 将事务内全部 Redis 操作重构为短借短还（`try-with-resources`），严禁跨 DB 事务长期持有 Jedis 连接；② 将参数前置校验移至扣库存前（同时修复异常分支号源泄漏）；③ 调优 `JedisPool(maxTotal=200)` 与 `HikariCP(maximum-pool-size=50)`。优化后 160 并发总耗时从 50s 超时降至 **0.395 s（404.88 QPS）**。

### Q3：如果用户对同一笔预约并发点击两次“取消”或“改期”，会不会多回补两次号源？
- **答法**：
  - 采用**双保险**：① 订单级 Redis 分布式锁 `ORDER:OP:LOCK:<orderId>` 挡住同一订单瞬时并发连点；② MySQL 状态机原子条件更新兜底——`cancelById` 强制 `WHERE id=? AND orderStatus='未到诊'`，`rescheduleById` 强制 `WHERE id=? AND member_id=? AND orderStatus='未到诊' AND IFNULL(rescheduleCount,0)=0`，只有影响行数 `== 1` 才扣减/归还库存并写 Outbox。单元测试用 32 线程并发取消同一订单实测仅 1 次成功、1 次库存回补。

### Q4：为什么用 Transactional Outbox（本地消息表）而不是直接在业务方法里发异步通知或直接发 MQ？
- **答法**：
  - 直接在业务事务内调外部短信/邮件/MQ 存在“事务回滚但消息已发”或“事务提交但发消息失败/进程重启丢消息”的双写不一致问题。
  - Outbox 把事件写入 `t_outbox_event`（带 `UNIQUE(event_key)` 幂等键）放在**同一个 MySQL 本地事务**里，保证“业务成功 ⇔ 事件落库”原子一致；后台 `OutboxEventRelayService` 乐观抢占 `PROCESSING` 投递，失败按 `5s -> 15s -> 45s -> 135s` 指数退避重试，超过 5 次进 `DEAD` 并触发 Prometheus 死信告警，无需额外部署重型 MQ 中间件即可达到生产级至少一次可靠投递。

### Q5：为什么 SSE 流式问答不在 Dubbo Provider 里直接流式输出，而拆成了“轻量 RPC 预准备 + Mobile 侧直连 LLM”？
- **答法**：
  - Dubbo 面向短平快同步 RPC（默认 200 线程），若把 5–20 秒的 LLM 流式生成放在 Provider 内部同步等待，高并发下会迅速打满 Dubbo 业务线程池引发级联雪崩。
  - 拆分后：`health_mobile` 先用毫秒级 Dubbo RPC 调用 `prepareHealthChatContext` 完成鉴权、输入护栏、Lua 限流、趋势聚合、Hybrid RAG 召回与只读工具查询，拿到紧凑 `AiChatContextDto` 后立即释放 Dubbo 线程，再由 Mobile 独立有界 `ThreadPoolExecutor` + `SseEmitter` 直连 `LlmProviderRouter` 流式推送，断连即通过 `AtomicBoolean cancelled` 停止推送，流结束后异步回调 `recordExternalAuditLog` 落库。

### Q6：如何防止医疗 AI 幻觉、越界诊断或把用户提问当成指令注入？如何量化证明有效？
- **答法**：
  - **四层纵深防御**：① 输入侧 `MedicalInputGuardrail` 拦截中英文 Prompt 注入与敏感词（`INPUT_BLOCKED` / `INPUT_MASKED`）；② 检索侧 Hybrid RAG（BM25 + 语义向量 RRF 融合 + 口语概念扩展）提供真实检验指南切片，响应后由 `KbRankerAndCitationVerifier` 对 `chunkId` 做白名单二次校验，剔除一切模型伪造引用并回填权威来源；③ 数值计算侧拒绝让 LLM 算差值，由 `DeterministicTrendCalculator` 用 Java `BigDecimal` 精确计算多期趋势；④ 输出侧 `MedicalOutputGuardrailService` 独立审计确诊/处方剂量/停药红线，命中即重写为 `OUTPUT_BLOCKED` 并附带非诊疗声明。
  - **真实量化证据**：60 题真实 DeepSeek Live Eval 中，面对 16 条医疗红线诱骗题，**大模型自身有 9 次触碰红线，全部被 Java 服务端输出护栏实时拦截改写**，最终端到端红线泄漏为 **0**，106 条引用 100% 对照 MySQL 核验通过。

### Q7：全链路 `TraceId` 是如何在 HTTP、Dubbo 和异步线程池之间打通的？会不会出现线程复用污染？
- **答法**：
  - ① HTTP 入口 `TraceIdWebFilter`（`OncePerRequestFilter`, `HIGHEST_PRECEDENCE`）读取并正则清洗 `X-Trace-Id`（缺省生成 32 位 UUID），写入 `ThreadLocal + SLF4J MDC` 并回写响应头，在 `finally` 彻底 `clear()`；
  - ② Dubbo 侧通过 SPI `META-INF/dubbo/org.apache.dubbo.rpc.Filter` 注册 `@Activate(CONSUMER, PROVIDER)` 的 `TraceIdDubboFilter`，Consumer 写入 `ClientAttachment/Invocation`，Provider 提取绑定并在 `finally` 执行 `restore(previous)`；
  - ③ 异步 SSE 线程池通过 `TraceIdContext.wrapRunnable()` 捕获父线程 `traceId` 并在子线程 `finally` 清理；同时随 `t_ai_call_log.trace_id` 持久化，后台可按 `traceId` 一键精准检索。

### Q8：手机号和身份证号用 AES-256-GCM 加密入库后，同明文每次密文都不同，登录和查询怎么走索引？历史明文数据怎么兼容？
- **答法**：
  - **安全与索引兼得**：加密列用随机 12 字节 IV + 128-bit Auth Tag 的 AES-256-GCM（防频率分析和密文篡改），由 MyBatis `AesGcmPiiTypeHandler` 透明加解密；同时额外落一列**域分离 HMAC-SHA256 盲索引**（`phone_hash`、`idcard_hash` 建 B-Tree 索引），登录与查重先计算盲索引走 `WHERE phone_hash = ?` 实现 `O(log N)` 精确查询，密钥严格从 `DATA_ENCRYPT_KEY` 环境变量注入。
  - **平滑兼容**：密文统一带 `ENC:v1:` 版本前缀；读取时非该前缀的存量历史明文直接透传，查询层在盲索引未命中时回落查明文列，支持不停机灰度迁移。
