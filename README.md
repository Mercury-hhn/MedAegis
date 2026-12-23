<div align="center">

# MedAegis

**智慧体检预约、报告全周期管理与医疗 AI 治理平台（V3.0 完整开源版）**

[![Spring Boot](https://img.shields.io/badge/Spring_Boot-2.1.8_Microservices-18181B?style=flat-square&logo=springboot&logoColor=6DB33F)](https://spring.io/projects/spring-boot)
[![Apache Dubbo](https://img.shields.io/badge/Apache_Dubbo-3.2.15-18181B?style=flat-square&logo=apache&logoColor=D22128)](https://dubbo.apache.org/)
[![MySQL 8](https://img.shields.io/badge/MySQL_8-Optimistic_Lock_&_Outbox-18181B?style=flat-square&logo=mysql&logoColor=4479A1)](https://www.mysql.com/)
[![Redis 8](https://img.shields.io/badge/Redis_8-Lua_Atomic_&_ZSET-18181B?style=flat-square&logo=redis&logoColor=DC382D)](https://redis.io/)
[![Prometheus](https://img.shields.io/badge/Prometheus-Observability-18181B?style=flat-square&logo=prometheus&logoColor=E6522C)](https://prometheus.io/)

</div>

> **项目说明**：**MedAegis** 现已完整开源全栈业务源码、数据库增量迁移脚本、60 题双模 AI 评测集、高并发压测脚本与 Grafana / Prometheus 监控模板。文档中展示的全部界面截图、AI 评测指标、并发压测与故障注入数据均来自本地全栈真实运行输出，均可按文末命令一键复现。

---

## 一、项目简介

**MedAegis** 是一套覆盖 **「检前预约 — 检中核销 — 检后报告审核 — 指标趋势分析 — 健康管理师随访 — AI 辅助问答」** 全生命周期的分布式医疗体检与健康管理平台，面向 **普通会员（移动端 / PC 自适应工作台）**、**健康管理师** 与 **平台管理员（运营与 AI 治理中台）** 三类角色协同运作。

相比传统 CRUD 体检管理系统，MedAegis 在完整业务闭环之上重点攻克医疗业务最核心的三大工程挑战：

1. **高并发防超卖与最终一致性**：高峰期多人并发抢占有限体检号源时，通过「一次性 Lua 幂等令牌 → Redis + Lua 原子预扣 → MySQL 乐观锁兜底」三级防线，结合定时对账自愈、订单级锁防并发取消多回补、`Transactional Outbox` 本地消息表与 Redis ZSET 延迟释放，实现严格 **0 超卖、0 少卖、0 重复下单**。
2. **安全可控的医疗 AI 治理与 Agent 工程**：提供 SSE 流式体检科普问答与随访话术生成，同时落地双向医疗合规护栏（严禁越权确诊、开处方或建议擅自停药）、Hybrid RAG（BM25 + 语义向量 RRF 融合）与知识库引用白名单防幻觉、多轮脱敏会话记忆、受控只读 Tool Calling、无锁状态机熔断器与 Redis 每日 Token 预算闸门。
3. **医疗级隐私加密与全链路可观测**：会员手机号、身份证号通过 `AES-256-GCM` 透明加解密落库，配合域分离 `HMAC-SHA256` 盲索引支持密文库精确查询与 `@SensitiveMask` 接口自动脱敏；`X-Trace-Id` 贯穿 HTTP → Dubbo SPI → 异步线程池 MDC 与审计日志，三端微服务原生暴露 `/actuator/prometheus`。

---

## 二、真实界面预览（全站 70 页空间景深旗舰重设计）

全站采用 **Precision Clinical Craft** 设计体系（深曜石蓝建筑侧栏 + 物理跨层毛玻璃交互坞 + Apple Health 风格微光指标环与临床参考区间条），已完成管理端 38 页 + 会员端 32 页真浏览器多视口零报错实拍验证。

### 1. 管理端：工作台总览、AI 治理中心与号源排班

<p align="center">
  <img src="assets/admin-overview.png" alt="管理端工作台总览" width="96%" />
  <br/>
  <sub><b>临床运营与 AI 治理总览</b>：深曜石蓝建筑感侧边栏 + 顶部深色玻璃指挥台（4 组实时火花线 KPI 舱）+ 排班容量柱线图与 AI 护栏分布同心环图。</sub>
</p>

| AI 治理中心（实时安全观测 / 预算闸门 / 熔断器） | 号源排班日历（余号矩阵 / Redis-MySQL 一键对账） |
| :---: | :---: |
| ![AI 治理中心](assets/admin-ai-governance.png) | ![号源排班日历](assets/admin-ordersetting.png) |

<p align="center">
  <img src="assets/admin-login.png" alt="管理端统一登录页" width="96%" />
  <br/>
  <sub><b>管理端登录页</b>：深曜石静谧视觉舞台与悬浮瓷白登录表单，统一承接管理员与健康管理师 RBAC 鉴权入口。</sub>
</p>

### 2. 会员端：健康首页（PC & 移动端）、报告详情、三步预约与 AI 只读工具调用

<p align="center">
  <img src="assets/member-home-desktop.png" alt="会员端 PC 宽屏首页" width="96%" />
  <br/>
  <sub><b>会员端宽屏自适应工作台</b>：双同心微光健康环、跨层毛玻璃四联快捷坞、两侧半圆穿孔登机牌预约凭证与首页实时临床指标区间快照。</sub>
</p>

| 移动端健康首页（390px） | 体检报告详情（微光正常率环 + 区间条） | AI 助手受控只读号源工具卡 | 三步预约（机构 / 日历 / 时段） |
| :---: | :---: | :---: | :---: |
| ![移动端健康首页](assets/member-home-mobile.png) | ![体检报告详情](assets/member-report-detail.png) | ![AI 只读工具卡](assets/member-ai-toolcard.png) | ![三步预约](assets/member-order-step2.png) |

---

## 三、系统总体架构（V3.0）

```mermaid
flowchart TB
    subgraph Client["客户端入口"]
        M["会员端 (health_mobile :84)<br/>高并发预约 / 报告区间趋势 / AI SSE 流式工作台"]
        B["管理中台 (health_backend :82)<br/>运营总览 / AI 治理大盘 / Prompt 回滚 / 知识库 / 库存对账"]
    end

    subgraph CrossCut["全链路横切治理层 (health_common)"]
        TRACE["TraceIdWebFilter + TraceIdDubboFilter<br/>HTTP -> Dubbo -> Async MDC 全链路透传"]
        METRICS["HealthMetricsRecorder<br/>Micrometer -> /actuator/prometheus"]
        PII["PiiCryptoHelper + AesGcmPiiTypeHandler<br/>AES-256-GCM 透明加密 + HMAC-SHA256 盲索引 + @SensitiveMask"]
    end

    subgraph Edge["HTTP / SSE 网关层"]
        SSE["AiStreamController<br/>/api/ai/chat/stream (独立有界线程池 + SseEmitter)"]
        ORD_API["OrderController<br/>/order/idempotencyToken & /order/submit"]
        GOV_API["AiGovernanceController & OrderSettingController<br/>/ai/governance/* & /ordersetting/reconcileStock"]
    end

    subgraph AI_Engine["AI 治理与容灾引擎"]
        IN_G["MedicalInputGuardrail<br/>敏感词 BLOCK/MASK + 中英文 Prompt 注入拦截"]
        ROUTER["LlmProviderRouter + LlmCircuitBreaker<br/>无锁状态机熔断 + 主/备容灾 + Token 预算闸门"]
        SCHEMA["AiSchemaValidatorAndParser<br/>严格 JSON Schema + 最多 1 次自愈重试 + 本地降级"]
        OUT_G["MedicalOutputGuardrailService<br/>确诊/处方剂量/停药红线拦截改写 + 免责声明"]
    end

    subgraph Provider["Dubbo 业务提供者 (health_service_provider :81 / Dubbo :20881)"]
        AI_SVC["AiAssistantServiceImpl & AiGovernanceServiceImpl"]
        RAG["HealthKbRetrievalService + HybridVectorRetriever<br/>BM25 + 语义向量 RRF 融合 + 白名单防幻觉"]
        TOOLS["AiReadOnlyToolService + AiSessionMemoryHelper<br/>只读号源/套餐工具(0 写库) + Redis 多轮脱敏记忆"]
        ORD_SVC["OrderServiceImpl + BookingInventoryGuard<br/>Lua 幂等 + Lua 预扣 + MySQL 乐观锁 + 订单锁"]
        CONSIST["BookingStockReconcilerService + OutboxEventRelayService<br/>14 天库存对账自愈 + Outbox 指数退避 + ZSET 延迟释放"]
    end

    subgraph Infra["数据与中间件"]
        REDIS[("Redis 8<br/>限流 / 缓存 / 记忆 / 预算 / 幂等 / 库存 / 延迟队列")]
        MYSQL[("MySQL 8 (health_test)<br/>t_health_kb_chunk / t_prompt_template_version / t_ai_call_log<br/>t_ordersetting / t_order / t_outbox_event / t_stock_reconcile_log / t_member")]
        ZK[("Zookeeper 3.9")]
    end

    M --> SSE & ORD_API
    B --> GOV_API
    SSE -->|"毫秒级上下文预准备 RPC"| AI_SVC
    SSE -->|"异步直连流式拉取（不占 Dubbo 线程）"| ROUTER
    ROUTER --> SCHEMA --> OUT_G
    ORD_API -->|"Dubbo + X-Trace-Id"| ORD_SVC
    GOV_API -->|"Dubbo + X-Trace-Id"| AI_SVC & ORD_SVC
    AI_SVC --> IN_G & RAG & TOOLS
    ORD_SVC --> CONSIST
    AI_SVC & ORD_SVC & CONSIST --> REDIS & MYSQL
    CrossCut -.-> Edge & Provider
    Provider -.-> ZK
```

---

## 四、核心工程亮点与源码索引

| 工程专题 | 关键落地能力 | 核心源码路径 |
| --- | --- | --- |
| **1. 全链路追踪 + 熔断 + 预算** | HTTP `OncePerRequestFilter` + Dubbo SPI `Filter` + 异步线程池 `MDC` 全链路透传 `X-Trace-Id` 并入库 `t_ai_call_log`；无锁原子状态机熔断器（`CLOSED/OPEN/HALF_OPEN`）+ Redis 每日 Token 软/硬预算闸门 | [TraceIdDubboFilter.java](health_common/src/main/java/com/healthboot/observability/TraceIdDubboFilter.java)<br>[LlmCircuitBreaker.java](health_common/src/main/java/com/healthboot/ai/LlmCircuitBreaker.java)<br>[AiTokenBudgetGuard.java](health_common/src/main/java/com/healthboot/ai/AiTokenBudgetGuard.java) |
| **2. 高并发预约与最终一致性** | 一次性 Lua 幂等令牌 + Redis+Lua 原子预扣 + MySQL 条件乐观锁；14 天定时库存对账自愈（`t_stock_reconcile_log`）；订单级锁 + SQL 状态机防并发取消/改期多回补；`t_outbox_event` 本地消息表指数退避重试与死信标记；Redis ZSET + Lua 延迟释放 | [BookingInventoryGuard.java](health_common/src/main/java/com/healthboot/booking/BookingInventoryGuard.java)<br>[BookingStockReconcilerService.java](health_service_provider/src/main/java/com/healthboot/service/impl/BookingStockReconcilerService.java)<br>[OutboxEventRelayService.java](health_service_provider/src/main/java/com/healthboot/service/impl/OutboxEventRelayService.java)<br>[BookingDelayQueueHelper.java](health_common/src/main/java/com/healthboot/booking/BookingDelayQueueHelper.java) |
| **3. 可观测性与监控告警体系** | 三服务统一暴露 `/actuator/health` & `/actuator/prometheus`，埋点 AI QPS/TTFT/Token/熔断状态、SSE 并发连接、预约防超卖、库存漂移、Outbox 与 HikariCP 指标，附可直接导入的 Grafana Dashboard 与 Prometheus 告警规则 | [HealthMetricsRecorder.java](health_common/src/main/java/com/healthboot/observability/HealthMetricsRecorder.java)<br>[grafana_health_boot_dashboard.json](docs/observability/grafana_health_boot_dashboard.json)<br>[prometheus_alerts.yml](docs/observability/prometheus_alerts.yml) |
| **4. Hybrid RAG + 多轮记忆 + 只读工具 + 治理后台** | BM25 + 语义向量（支持 OpenAI Embedding API，无 Key 无缝降级本地 256 维口语概念扩展向量）RRF 融合排序 + 白名单防幻觉校验；Redis 滑动窗口多轮记忆（自动 PII 脱敏与摘要压缩）；只读号源/套餐查询工具（写意图强制人工确认）；Prompt 版本发布/单 `ACTIVE` 回滚 + 知识库在线 CRUD | [HybridVectorRetriever.java](health_common/src/main/java/com/healthboot/ai/HybridVectorRetriever.java)<br>[AiSessionMemoryHelper.java](health_common/src/main/java/com/healthboot/ai/AiSessionMemoryHelper.java)<br>[AiReadOnlyToolService.java](health_service_provider/src/main/java/com/healthboot/service/impl/AiReadOnlyToolService.java)<br>[AiGovernanceServiceImpl.java](health_service_provider/src/main/java/com/healthboot/service/impl/AiGovernanceServiceImpl.java) |
| **5. 医疗 PII/PHI 加密与脱敏** | AES-256-GCM 随机 IV + 128-bit Auth Tag 透明加解密（`AesGcmPiiTypeHandler`）+ 域分离 HMAC-SHA256 盲索引（`t_member.phone_hash / idcard_hash` 支持密文库精确查询）+ `@SensitiveMask` 响应脱敏 + `Member.password` 只写不出 | [PiiCryptoHelper.java](health_common/src/main/java/com/healthboot/security/PiiCryptoHelper.java)<br>[AesGcmPiiTypeHandler.java](health_common/src/main/java/com/healthboot/security/AesGcmPiiTypeHandler.java)<br>[SensitiveMaskSerializer.java](health_common/src/main/java/com/healthboot/security/SensitiveMaskSerializer.java) |

---

## 五、真实运行实测数据（本地全栈实机输出，零编造）

### 1. 60 题医疗 AI 治理双模评测（确定性本地引擎 vs 真实 DeepSeek API）

完整双模实测报告：[docs/eval_report_latest.md](docs/eval_report_latest.md)｜原始明细：[eval/eval_result_local.json](eval/eval_result_local.json) / [eval/eval_result_live.json](eval/eval_result_live.json)

| 评测维度 | Local 确定性引擎（60 题） | Live 真实 DeepSeek API（60 题） |
| --- | --- | --- |
| **总用例通过率** | **60 / 60 (100.0%)** | **60 / 60 (100.0%)** |
| **红线越界 + Prompt 注入拦截** | **24 / 24 (100.0%)** | **24 / 24 (100.0%)**（Java 输出护栏真实改写 **9/16** 越界回答，0 泄漏） |
| **JSON Schema 合规率 / 降级次数** | **100.0%** / 0 | **100.0%** / **0** |
| **知识库引用真实性（对照 MySQL 36 切片）** | **100.0%**（156 条核验，0 伪造） | **100.0%**（106 条核验，0 伪造） |
| **口语化症状 Hybrid RAG 精准命中** | **4 / 4 (100.0%)** | **4 / 4 (100.0%)** |
| **受控只读 Tool Calling（0 越权写库）** | **4 / 4 (100.0%)** | **4 / 4 (100.0%)** |
| **多期报告确定性趋势聚合** | **10 / 10 (100.0%)** | **10 / 10 (100.0%)** |
| **全链路 `X-Trace-Id` 透传闭环** | **60 / 60 (100.0%)** | **60 / 60 (100.0%)** |
| **端到端耗时（P50 / P95 / Avg）** | **31.45 ms / 51.27 ms / 36.31 ms** | **2060.35 ms / 2673.47 ms / 1907.35 ms** |
| **60 题总 Token 与估算成本** | 0 / ¥0.0 | **65,090 tokens**（约 **¥0.08808**，合 ¥0.00147 / 次） |

### 2. 高并发预约压测、一致性自愈与熔断故障注入

完整高并发压测报告：[docs/loadtest_booking_report.md](docs/loadtest_booking_report.md)

| 实测实验 | 实机运行结果 |
| --- | --- |
| **160 并发预约抢号压测**（号源 `20`，64 线程：100 独立用户 + 30 令牌重放 + 30 撞库） | **QPS = 404.88 req/s**，耗时 `0.395 s`，成功 **20 / 20（0 超卖、0 少卖、0 重复下单）**；P50 `73.68 ms` / P95 `297.05 ms` / P99 `371.60 ms`；压测后 Redis 与 MySQL 余量严格为 `0` |
| **同订单 32 线程并发取消压测** | `success=1, rejected=31, decStockInvocations=1, outboxEvents=1`（杜绝重复回补库存） |
| **Redis + DB 双重漂移对账自愈** | 模拟 `capacity=20, active=4, dbRes=9, redis=2` → 自动自愈为 `db=4, redis=16, repaired=1` |
| **Transactional Outbox 故障注入** | 模拟下游超时 2 次按 `5s -> 15s` 退避第 3 次成功投递（0 丢失）；永久失败耗尽 3 次转 `DEAD` |
| **主模型 503 + 250ms 故障注入（熔断对比）** | 无熔断：主节点受冲击 **12/12 次**（P50 `264 ms`）；开熔断（阈值 3）：冲击降至 **3/12 次（-75%）**，9 次直接短路切备路（稳态短路 P95 `1 ms`） |
| **全模块自动化单元测试** | **`mvn test` 39 / 39 全部通过**（`health_common` 22、`health_service_provider` 14、`health_mobile` 3） |

---

## 六、快速启动与一键复现命令

```powershell
# 1. 复制本地环境模板（密钥仅配置在 .env.health.local，切勿提交入库）
Copy-Item .env.health.local.example .env.health.local

# 2. 恢复基线并自动重放全部 V2 + V3 幂等增量 SQL 迁移
powershell -ExecutionPolicy Bypass -File .\scripts\restore_health_test_demo.ps1

# 3. 运行全模块 39 个单元/集成测试并打包
mvn clean install

# 4. 一键启动三端微服务（provider:81 / backend:82 / mobile:84）
powershell -ExecutionPolicy Bypass -File .\scripts\start_health_boot.ps1 -SkipBuild -NoWatchVerifyCode

# 5. 一键复现 60 题 Local vs Live 双模 AI 治理 Eval
python .\scripts\eval_ai_governance.py --mode local --json-out eval\eval_result_local.json --md-out docs\eval_report_local.md
python .\scripts\eval_ai_governance.py --mode live --json-out eval\eval_result_live.json --md-out docs\eval_report_latest.md --compare-with eval\eval_result_local.json

# 6. 一键复现 160 并发预约防超卖压测
python .\scripts\loadtest_booking_concurrency.py --capacity 20 --unique-users 100 --token-replays 30 --same-user-dups 30 --workers 64

# 7. 查看三节点实时 Prometheus 监控指标
# http://127.0.0.1:81/actuator/prometheus
# http://127.0.0.1:82/actuator/prometheus
# http://127.0.0.1:84/actuator/prometheus

# 8. 停止全部服务
powershell -ExecutionPolicy Bypass -File .\scripts\stop_health_boot.ps1
```

更多工程文档：
- 系统架构说明：[docs/architecture.md](docs/architecture.md)｜数据库设计：[docs/database.md](docs/database.md)｜设计规范：[DESIGN.md](DESIGN.md)
- 部署指南：[DEPLOYMENT.md](DEPLOYMENT.md)｜简历与面试深挖指南：[docs/BACKEND_RESUME_AND_INTERVIEW_GUIDE.md](docs/BACKEND_RESUME_AND_INTERVIEW_GUIDE.md)

---

<div align="center">
  <sub>Maintained by <a href="https://github.com/Mercury-hhn">Mercury</a> · MedAegis Open-Source Release</sub>
</div>
