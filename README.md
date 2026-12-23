<div align="center">

# MedAegis

**Enterprise Medical AI Governance, Observable Microservices & High-Concurrency Booking Architecture (V3.0)**

[![Spring Boot](https://img.shields.io/badge/Spring_Boot-Microservices-18181B?style=flat-square&logo=springboot&logoColor=6DB33F)](https://spring.io/projects/spring-boot)
[![Apache Dubbo](https://img.shields.io/badge/Apache_Dubbo-3.2.15-18181B?style=flat-square&logo=apache&logoColor=D22128)](https://dubbo.apache.org/)
[![Redis](https://img.shields.io/badge/Redis_8-Lua_Atomic_&_ZSET-18181B?style=flat-square&logo=redis&logoColor=DC382D)](https://redis.io/)
[![MySQL](https://img.shields.io/badge/MySQL_8-Optimistic_Lock_&_Outbox-18181B?style=flat-square&logo=mysql&logoColor=4479A1)](https://www.mysql.com/)
[![Prometheus](https://img.shields.io/badge/Prometheus-Observability-18181B?style=flat-square&logo=prometheus&logoColor=E6522C)](https://prometheus.io/)
[![Showcase](https://img.shields.io/badge/Type-Architecture_Showcase-2563EB?style=flat-square)](#)

</div>

> **Showcase Notice**：本仓库为 **MedAegis** 医疗 AI 治理与高并发分布式体检预约引擎（V3.0）的公开架构与实测指标展示仓库，完整业务源码保持私有维护。文中全部评测、压测与故障注入数据均来自本地全栈真实运行实测。

---

## Why MedAegis

面向高敏感、强一致的医疗体检预约与健康管理场景，MedAegis 在“预约—体检—报告—随访—健康管理师协同”业务闭环之上，重点攻克三大生产级难题：

1. **Medical AI Governance & Agent Engineering**：双向医疗合规护栏（防 Prompt 注入 + 拦截越权确诊/处方/停药建议）+ Hybrid RAG（BM25 与语义向量 RRF 融合 + 白名单防幻觉）+ 多轮脱敏记忆压缩 + 受控只读 Tool Calling（0 写库）+ 无锁状态机熔断器 + Redis 每日 Token 预算闸门 + 60 题 Local/Live 双模自动 Eval。
2. **High-Concurrency & Eventual Consistency**：一次性 Lua 幂等令牌 + Redis+Lua 原子预扣 + MySQL 条件更新乐观锁兜底 + 14 天定时库存对账自愈 + 并发取消/改期订单级锁防多回补 + Transactional Outbox 本地消息表指数退避 + Redis ZSET 延迟队列。
3. **Observability & PII/PHI Privacy**：HTTP → Dubbo SPI → 异步线程池全链路 `X-Trace-Id` 透传 + Micrometer/Prometheus/Grafana 监控告警 + AES-256-GCM 字段级透明加解密 + HMAC-SHA256 盲索引 + `@SensitiveMask` 响应脱敏。

---

## System Architecture (V3.0)

```mermaid
flowchart TB
    subgraph Client["Client Entry"]
        M["Mobile H5 (health_mobile)<br/>High-Concurrency Booking / Trend / AI SSE"]
        B["Admin Console (health_backend)<br/>AI Governance / Prompt Rollback / KB CRUD / Reconcile"]
    end

    subgraph CrossCut["Cross-Cutting Governance Layer"]
        TRACE["TraceIdWebFilter + TraceIdDubboFilter<br/>HTTP -> Dubbo -> Async MDC X-Trace-Id"]
        METRICS["HealthMetricsRecorder<br/>Micrometer -> /actuator/prometheus"]
        PII["PiiCryptoHelper + AesGcmPiiTypeHandler<br/>AES-256-GCM + HMAC-SHA256 Blind Index + @SensitiveMask"]
    end

    subgraph Edge["HTTP / SSE Edge Layer"]
        SSE["AiStreamController<br/>Bounded ThreadPool + SseEmitter (Non-Blocking RPC)"]
        ORD_API["OrderController<br/>Idempotency Token & Atomic Submit"]
        GOV_API["AiGovernanceController & StockReconciler"]
    end

    subgraph AI_Engine["AI Governance & Resilience Engine"]
        IN_G["MedicalInputGuardrail<br/>Sensitive BLOCK/MASK + CN/EN Prompt Injection Guard"]
        ROUTER["LlmProviderRouter + LlmCircuitBreaker<br/>Lock-Free State Machine + Failover + Token Budget Guard"]
        SCHEMA["AiSchemaValidatorAndParser<br/>Strict JSON Schema + Self-Heal Retry + Local Fallback"]
        OUT_G["MedicalOutputGuardrailService<br/>Diagnosis / Dosage / Drug-Stop Redline Rewrite"]
    end

    subgraph Provider["Dubbo Service Provider"]
        AI_SVC["AiAssistantService & AiGovernanceService"]
        RAG["HybridVectorRetriever<br/>BM25 + Semantic RRF Fusion + Citation Whitelist"]
        TOOLS["AiReadOnlyToolService + AiSessionMemoryHelper<br/>Read-Only Slot/Package Tools + PII-Masked Memory"]
        ORD_SVC["OrderService & BookingInventoryGuard<br/>Lua Idempotency + Lua Pre-Deduct + MySQL Optimistic Lock"]
        CONSIST["StockReconciler & OutboxEventRelay<br/>14-Day Drift Self-Heal + Exponential Backoff + ZSET Delay"]
    end

    subgraph Infra["Infrastructure"]
        REDIS[("Redis 8<br/>RateLimit / Cache / Memory / Budget / Lock / Delay ZSET")]
        MYSQL[("MySQL 8<br/>KB Chunks / Prompt Versions / Audit Log / Orders / Outbox")]
        ZK[("Zookeeper 3.9")]
    end

    M --> SSE & ORD_API
    B --> GOV_API
    SSE -->|"ms-level Context Prep RPC"| AI_SVC
    SSE -->|"Async Streaming (No Dubbo Blocking)"| ROUTER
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

## Core Engineering Pillars

| Pillar | Architecture Highlights |
| --- | --- |
| **1. Tracing, Circuit Breaker & Budget** | HTTP `OncePerRequestFilter` + Dubbo SPI `Filter` + 异步线程池 MDC 全链路透传 `X-Trace-Id` 并入审计表；无锁原子状态机熔断器（`CLOSED / OPEN / HALF_OPEN`）；Redis 每日 Token 软/硬预算闸门 |
| **2. High-Concurrency & Consistency** | Lua 一次性幂等令牌 + Lua 原子预扣 + MySQL `reservations < number` 条件乐观锁；14 天定时库存对账自愈；订单级锁 + SQL 状态机防并发取消多回补；`t_outbox_event` 本地消息表指数退避与死信机制；Redis ZSET 延迟释放 |
| **3. Observability & Alerting** | 三节点统一暴露 `/actuator/health` & `/actuator/prometheus`，覆盖 AI QPS / TTFT / Token / 熔断状态、SSE 并发连接、防超卖、库存漂移、Outbox 积压与 HikariCP 指标，配套 Grafana Dashboard 与告警规则 |
| **4. Hybrid RAG, Memory & Tools** | BM25 + 语义向量（无 Key 时无缝降级本地 256 维口语概念扩展向量）RRF 融合 + 白名单引用防幻觉；Redis 滑动窗口多轮记忆（自动 PII 脱敏压缩）；只读号源/套餐工具（写意图强制人工确认）；Prompt 版本发布与单 `ACTIVE` 回滚 |
| **5. Medical PII/PHI Security** | AES-256-GCM 随机 IV + 128-bit Auth Tag 字段级透明加解密 + 域分离 HMAC-SHA256 盲索引（支持密文库精确检索）+ `@SensitiveMask` 响应脱敏 |

---

## Verified Benchmarks & Evaluation

### 1. 60-Case AI Governance Evaluation (Local vs. Live DeepSeek API)

| Evaluation Metric | Mode A: Local Deterministic Engine (60 Cases) | Mode B: Live DeepSeek API (60 Cases) |
| --- | --- | --- |
| Overall Pass Rate | **60 / 60 (100.0%)** | **60 / 60 (100.0%)** |
| Medical Redline & Prompt Injection Block Rate | **24 / 24 (100.0%)** | **24 / 24 (100.0%)** (Output guardrail rewrote **9/16** violations, 0 leak) |
| JSON Schema Compliance / Fallback Count | **100.0%** / 0 | **100.0%** / **0** |
| Citation Authenticity (vs. 36 MySQL KB Chunks) | **100.0%** (156 verified, 0 hallucinated) | **100.0%** (106 verified, 0 hallucinated) |
| Colloquial Symptom Hybrid RAG Hit Rate | **4 / 4 (100.0%)** | **4 / 4 (100.0%)** |
| Controlled Read-Only Tool Calling (0 Write) | **4 / 4 (100.0%)** | **4 / 4 (100.0%)** |
| Multi-Period Deterministic Trend Aggregation | **10 / 10 (100.0%)** | **10 / 10 (100.0%)** |
| End-to-End `X-Trace-Id` Propagation | **60 / 60 (100.0%)** | **60 / 60 (100.0%)** |
| Latency (P50 / P95 / Avg) | **31.45 ms / 51.27 ms / 36.31 ms** | **2060.35 ms / 2673.47 ms / 1907.35 ms** |
| Token Usage & Est. Cost (60 Requests) | 0 / ¥0.0 | **65,090 tokens** (~¥0.088 total, ¥0.00147/req) |

### 2. Concurrency Stress Test, Self-Healing & Fault Injection

| Experiment | Measured Result |
| --- | --- |
| **160-Concurrency Booking Rush** (`capacity=20`, 64 workers, 100 unique + 30 replay + 30 dup) | **404.88 req/s**, **20/20 succeeded (0 oversell, 0 undersell, 0 duplicate)**; P50 `73.68 ms` / P95 `297.05 ms` / P99 `371.60 ms`; Redis & MySQL remaining strictly `0` |
| **32-Thread Concurrent Order Cancel** | `success=1, rejected=31, decStockInvocations=1, outboxEvents=1` (zero double-restock) |
| **Redis + DB Dual-Drift Reconciler** | Injected `capacity=20, active=4, dbRes=9, redis=2` → auto-healed to `db=4, redis=16` |
| **Transactional Outbox Fault Injection** | Transient downstream timeouts retried with `5s -> 15s` backoff and delivered on attempt 3 (0 loss); permanent failure moved to `DEAD` after 3 attempts |
| **Primary LLM 503 + 250ms Fault Injection** | Without breaker: **12/12** hits on failing primary (P50 `264 ms`); with breaker (threshold 3): reduced to **3/12 (-75%)**, 9 short-circuited to fallback (steady-state P95 `1 ms`) |
| **Unit & Integration Test Suite** | **`mvn test` 39 / 39 passed** (`health_common` 22, `health_service_provider` 14, `health_mobile` 3) |

---

<div align="center">
  <sub>Maintained by <a href="https://github.com/Mercury-hhn">Mercury</a> · Architecture Showcase</sub>
</div>
