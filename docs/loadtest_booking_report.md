# 体检预约高并发防超卖压测报告（实测）

> 压测时间：`2026-12-23 00:41:35`  
> 压测链路：`HTTP POST http://127.0.0.1:84/order/submit` → `health_mobile (84)` → `Dubbo` → `health_service_provider (81)` → `Redis (6380) + Lua 原子预扣/幂等消费` → `MySQL (3306) 乐观条件更新`  
> 压测配置：测试日期 `2026-12-30`，号源上限 `N = 20`，并发线程数 `64`，总并发请求 `M = 160`（独立用户抢号 `100` + 重复幂等令牌重放 `30` + 同会员并发撞库 `30`）

## 一、核心并发与一致性实测指标

| 指标项 | 实测值 | 验收标准 | 结论 |
| --- | --- | --- | --- |
| 总并发请求数（M） | **160** | ≥ 100 | PASS |
| 实际成功预约数（HTTP / DB `t_order`） | **20 / 20** | 严格等于 N=20（**0 超卖**） | PASS |
| `t_ordersetting.reservations` | **20 / 20** | 严格等于 N=20 | PASS |
| 同会员同日同套餐最大有效订单数 | **1** | ≤ 1（**0 重复订单**） | PASS |
| Redis 余量 vs MySQL 余量 | **Redis=0 / MySQL=0** | 严格一致（0 == 0） | PASS |
| 被防超卖/幂等/防重拦截请求数 | **140** | M - N = 140 | PASS |
| 实测吞吐量（QPS） | **404.88 req/s**（总耗时 0.395 s） | 真实测量 | RECORDED |
| 端到端延迟（P50 / P95 / P99 / Avg） | **73.68 ms / 297.05 ms / 371.6 ms / 101.66 ms** | 真实测量 | RECORDED |

## 二、请求响应分布明细

| 响应结果分类 | 请求数 | 占比 |
| --- | --- | --- |
| 预约已满 | 86 | 53.75% |
| 请勿重复提交（幂等令牌无效或已使用） | 30 | 18.75% |
| 请勿重复提交 | 24 | 15.0% |
| 预约成功 | 20 | 12.5% |

## 三、一键复现命令

```powershell
# 1. 确保三端服务与 Redis/MySQL/Zookeeper 运行中
powershell -ExecutionPolicy Bypass -File .\scripts\start_health_boot.ps1 -SkipBuild -NoWatchVerifyCode

# 2. 执行 160 并发（N=20 号源上限 + 30 幂等重放 + 30 同会员撞库）压测
python .\scripts\loadtest_booking_concurrency.py --capacity 20 --unique-users 100 --token-replays 30 --same-user-dups 30 --workers 64
```

说明：压测脚本默认在完成 MySQL/Redis 硬性断言后自动清理临时压测日期与虚拟账号，避免污染演示库数据（传入 `--keep-data` 可保留现场）。
