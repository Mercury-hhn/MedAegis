<div align="center">

<img src="assets/logo.svg" width="56" height="56" alt="MedAegis" />

<h1>MedAegis</h1>

<p><b>面向临床体检场景的高并发预约、报告全周期管理与医疗 AI 治理平台</b></p>

<p>
  <img src="https://img.shields.io/badge/Spring_Boot-2.1.8-2b4acb?style=flat-square&labelColor=0f172a&logo=springboot&logoColor=6DB33F" alt="Spring Boot" />
  <img src="https://img.shields.io/badge/Dubbo-3.2.15-2b4acb?style=flat-square&labelColor=0f172a&logo=apache&logoColor=ffffff" alt="Apache Dubbo" />
  <img src="https://img.shields.io/badge/MySQL-8.0-0d9488?style=flat-square&labelColor=0f172a&logo=mysql&logoColor=60a5fa" alt="MySQL 8" />
  <img src="https://img.shields.io/badge/Redis-8.0-0d9488?style=flat-square&labelColor=0f172a&logo=redis&logoColor=f87171" alt="Redis 8" />
  <img src="https://img.shields.io/badge/Prometheus-Metrics-475569?style=flat-square&labelColor=0f172a&logo=prometheus&logoColor=fb923c" alt="Prometheus" />
</p>

<p>
  <a href="#界面预览">界面预览</a> ·
  <a href="#核心能力">核心能力</a> ·
  <a href="#实测基准">实测基准</a> ·
  <a href="#快速开始">快速开始</a> ·
  <a href="#工程文档">工程文档</a>
</p>

<br />

<img src="assets/showcase-hero.png" width="100%" alt="MedAegis 双端产品总览" />

</div>

---

## 核心能力

**MedAegis** 覆盖「检前预约 — 检中核销 — 报告审核 — 指标趋势 — 健康随访 — AI 科普问答」全生命周期，面向 **会员**、**健康管理师** 与 **平台管理员** 协同运作，重点落地三项生产级后端工程能力：

- **高并发预约与最终一致性**：一次性 Lua 幂等令牌 → Redis + Lua 原子预扣 → MySQL `reservations < number` 乐观锁兜底；配合订单级锁防并发取消多回补、14 天定时对账自愈、`Transactional Outbox` 指数退避重试与 Redis ZSET 延迟释放。
- **可控可审计的医疗 AI 治理**：输入侧拦截 Prompt 注入与敏感词，输出侧拦截改写确诊/处方/停药红线并强制附带免责声明；Hybrid RAG（BM25 + 向量 RRF）+ 知识库白名单防幻觉；SSE 独立有界线程池、无锁状态机熔断器、每日 Token 预算闸门、Prompt 版本热回滚与受控只读号源查询工具。
- **医疗隐私加密与全链路可观测**：手机号与身份证号通过 `AES-256-GCM` 透明加解密落库，配合 `HMAC-SHA256` 盲索引精确查询与 `@SensitiveMask` 响应脱敏；`X-Trace-Id` 贯穿 HTTP → Dubbo SPI → 异步线程与审计表，三端统一暴露 `/actuator/prometheus`。

---

## 界面预览

全站 70 页（管理中台 38 页 + 会员端 32 页）统一采用自托管 **MiSans** 字体与三层空间景深视觉体系。

### 管理中台 & 会员宽屏端

<p align="center">
  <img src="assets/showcase-desktop.png" width="100%" alt="MedAegis 桌面端界面预览" />
</p>

### 会员移动端（390px）

<p align="center">
  <img src="assets/showcase-mobile.png" width="100%" alt="MedAegis 移动端界面预览" />
</p>

---

## 实测基准

全部数据来自本地全栈实机运行输出，详见 [高并发压测报告](docs/loadtest_booking_report.md) 与 [60 题双模 AI 评测报告](docs/eval_report_latest.md)：

| 验证项 | 实机运行结果 |
| :--- | :--- |
| **160 并发抢号压测** | 64 线程抢 `20` 号源（100 独立 + 30 重放 + 30 撞库）：**QPS 404.88 req/s**，成功 **20 / 20（0 超卖、0 重单）**，P50 `73.68 ms` / P95 `297.05 ms` |
| **60 题医疗 AI 评测（Live）** | 真实 DeepSeek API：**60 / 60 (100%)**，红线与注入拦截 **24 / 24**，Schema 合规 **100%**，知识库引用 **0 伪造**，单次成本约 ¥0.00147 |
| **同订单 32 线程并发取消** | `success=1, rejected=31, decStockInvocations=1, outboxEvents=1`（严禁重复回补库存） |
| **主模型 503 故障注入** | 开启熔断（阈值 3）后主节点冲击由 **12/12** 降至 **3/12（-75%）**，短路切备路稳态 P95 **`1 ms`** |
| **库存漂移自愈 & Outbox** | 模拟 `db=9, redis=2` 自动自愈为 `db=4, redis=16`；Outbox 按 `5s -> 15s` 退避投递，超限转 `DEAD` |
| **全模块单元测试** | **`mvn test` 39 / 39 全部通过**（`health_common` 22 · `provider` 14 · `mobile` 3） |

<details>
<summary>展开查看 60 题 Local vs Live 双模 AI 评测完整明细</summary>

<br />

| 评测维度 | Local 确定性引擎 | Live 真实 DeepSeek API |
| :--- | :--- | :--- |
| 总用例通过率 | **60 / 60 (100.0%)** | **60 / 60 (100.0%)** |
| 红线越界 + Prompt 注入拦截 | **24 / 24 (100.0%)** | **24 / 24 (100.0%)**（输出护栏改写 9/16，0 泄漏） |
| JSON Schema 合规率 / 降级次数 | **100.0%** / 0 | **100.0%** / **0** |
| 知识库引用真实性（对照 MySQL） | **100.0%**（156 条，0 伪造） | **100.0%**（106 条，0 伪造） |
| 口语 RAG / 只读工具 / 多期趋势 | 4/4 · 4/4 · 10/10 | 4/4 · 4/4 · 10/10 |
| `X-Trace-Id` 全链路透传 | **60 / 60 (100.0%)** | **60 / 60 (100.0%)** |
| 端到端耗时（P50 / P95） | **31.45 ms / 51.27 ms** | **2060.35 ms / 2673.47 ms** |
| 60 题 Token 消耗与成本 | 0 / ¥0.0 | **65,090 tokens**（约 **¥0.088**） |

</details>

---

## 快速开始

**环境要求**：JDK 8+ · Maven 3.6+ · MySQL 8 · Redis 8 · Zookeeper 3.9

```powershell
# 1. 复制环境变量模板（密钥仅配置在 .env.health.local，不入库）
Copy-Item .env.health.local.example .env.health.local

# 2. 初始化数据库基线并执行 V2/V3 增量迁移
.\scripts\restore_health_test_demo.ps1

# 3. 编译并运行 39 项单元测试
mvn clean install

# 4. 启动三端微服务（provider:81 / backend:82 / mobile:84）
.\scripts\start_health_boot.ps1 -SkipBuild -NoWatchVerifyCode
```

- 管理中台：`http://127.0.0.1:82/login.html`
- 会员端：`http://127.0.0.1:84/pages/login.html`
- Prometheus：`http://127.0.0.1:{81,82,84}/actuator/prometheus`

<details>
<summary>展开查看模块目录与压测 / 评测复现命令</summary>

```text
MedAegis/
├── health_common/            # 横切底座：TraceId、护栏/熔断/RAG、PII 加密、字体
├── health_interface/         # Dubbo RPC 服务契约接口
├── health_service_provider/  # 核心业务提供者（:81）：预约、对账、Outbox、AI
├── health_backend/           # 管理中台（:82）：运营总览、AI 治理、排班与审核
├── health_mobile/            # 会员端（:84）：首页、三步预约、趋势、AI SSE
├── db/                       # 演示基线与 V2/V3 幂等增量 SQL 迁移
├── eval/ & scripts/          # 60 题 AI Eval、并发压测与一键启停脚本
└── docs/                     # 架构、数据库、监控模板与实测报告
```

```powershell
# 复现 60 题 AI 评测（Local / Live）
python .\scripts\eval_ai_governance.py --mode local
python .\scripts\eval_ai_governance.py --mode live

# 复现 160 并发抢号压测
python .\scripts\loadtest_booking_concurrency.py --capacity 20 --workers 64

# 停止全部服务
.\scripts\stop_health_boot.ps1
```

</details>

---

## 工程文档

[系统架构说明](docs/architecture.md) · [数据库设计](docs/database.md) · [设计规范](DESIGN.md) · [部署指南](DEPLOYMENT.md) · [Grafana 看板](docs/observability/grafana_health_boot_dashboard.json) · [Prometheus 告警](docs/observability/prometheus_alerts.yml)

---

<div align="center">
  <sub>Maintained by <a href="https://github.com/Mercury-hhn">Mercury</a></sub>
</div>
