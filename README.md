<div align="center">

# MedAegis

**智慧体检预约、报告全周期管理与医疗 AI 治理平台**

[![Spring Boot](https://img.shields.io/badge/Spring_Boot-2.1.8-18181B?style=flat-square&logo=springboot&logoColor=6DB33F)](https://spring.io/projects/spring-boot)
[![Apache Dubbo](https://img.shields.io/badge/Apache_Dubbo-3.2.15-18181B?style=flat-square&logo=apache&logoColor=D22128)](https://dubbo.apache.org/)
[![MySQL 8](https://img.shields.io/badge/MySQL-8.0-18181B?style=flat-square&logo=mysql&logoColor=4479A1)](https://www.mysql.com/)
[![Redis 8](https://img.shields.io/badge/Redis-8.0-18181B?style=flat-square&logo=redis&logoColor=DC382D)](https://redis.io/)
[![Prometheus](https://img.shields.io/badge/Prometheus-Observability-18181B?style=flat-square&logo=prometheus&logoColor=E6522C)](https://prometheus.io/)

<p>
  <a href="#界面预览">界面预览</a> ·
  <a href="#核心能力">核心能力</a> ·
  <a href="#项目结构与技术栈">技术栈</a> ·
  <a href="#实测基准">实测基准</a> ·
  <a href="#快速启动">快速启动</a> ·
  <a href="#工程文档">工程文档</a>
</p>

<br />

<img src="assets/admin-overview.png" width="100%" alt="MedAegis 临床运营与 AI 治理总览" />
<sub>管理中台总览 · 实时聚合会员档案、排班号源容量与全链路 AI 安全可观测指标</sub>

</div>

---

## 简介

**MedAegis** 覆盖 **检前预约 — 检中核销 — 检后报告审核 — 指标趋势分析 — 健康随访 — AI 科普问答** 全流程，面向 **会员（移动端 / PC 自适应）**、**健康管理师** 与 **平台管理员** 协同运作。

项目在完整医疗业务闭环之外，重点落地三项生产级工程能力：
- **高并发防超卖与强一致**：Lua 幂等令牌 + Redis 原子预扣 + MySQL 乐观锁，配合定时对账自愈与 Outbox 事务发件箱。
- **可控可审计的医疗 AI 治理**：双向医疗红线护栏、Hybrid RAG 引用白名单防幻觉、受控只读 Tool Calling、无锁熔断与 Token 预算闸门。
- **隐私加密与全链路可观测**：`AES-256-GCM` 字段级加密 + `HMAC-SHA256` 盲索引 + `X-Trace-Id` 跨服务透传 + Prometheus / Grafana 监控告警。

---

## 界面预览

### 桌面端工作台（管理中台 & 会员宽屏端）

<table>
  <tr>
    <td align="center" width="50%">
      <img src="assets/admin-ai-governance.png" width="420" alt="AI 治理中心" />
      <br />
      <sub><b>AI 治理中心</b> · 护栏分布、Token 预算与无锁熔断观测</sub>
    </td>
    <td align="center" width="50%">
      <img src="assets/admin-ordersetting.png" width="420" alt="号源排班日历" />
      <br />
      <sub><b>号源排班日历</b> · 月度余号矩阵与 Redis/MySQL 一键对账</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src="assets/member-home-desktop.png" width="420" alt="会员端 PC 宽屏首页" />
      <br />
      <sub><b>会员宽屏工作台</b> · 双环达标率、穿孔凭证与临床指标快照</sub>
    </td>
    <td align="center" width="50%">
      <img src="assets/admin-login.png" width="420" alt="管理中台登录页" />
      <br />
      <sub><b>统一认证入口</b> · Spring Security RBAC 角色与机构权限隔离</sub>
    </td>
  </tr>
</table>

### 会员移动端（390px）

<table>
  <tr>
    <td align="center" width="25%">
      <img src="assets/member-home-mobile.png" width="190" alt="移动端健康首页" />
      <br />
      <sub><b>健康首页</b></sub>
    </td>
    <td align="center" width="25%">
      <img src="assets/member-report-detail.png" width="190" alt="体检报告详情" />
      <br />
      <sub><b>报告区间详情</b></sub>
    </td>
    <td align="center" width="25%">
      <img src="assets/member-ai-toolcard.png" width="190" alt="AI 只读号源工具卡" />
      <br />
      <sub><b>AI 只读工具卡</b></sub>
    </td>
    <td align="center" width="25%">
      <img src="assets/member-order-step2.png" width="190" alt="三步预约办理" />
      <br />
      <sub><b>三步预约办理</b></sub>
    </td>
  </tr>
</table>

---

## 核心能力

- **高并发预约与最终一致性**
  - 三级防超卖：一次性 Lua 幂等令牌 → Redis + Lua 原子预扣 → MySQL `reservations < number` 乐观锁兜底。
  - 一致性自愈：订单级锁防并发取消多回补、14 天定时库存对账修复、`Transactional Outbox` 指数退避重试与死信隔离、Redis ZSET 延迟释放。
- **医疗 AI 治理与 Agent 工程**
  - 双向医疗护栏：输入侧拦截中英文 Prompt 注入与敏感词；输出侧拦截改写确诊、处方剂量、停药等红线回答并强制附带免责声明。
  - Hybrid RAG 与防幻觉：BM25 + 语义向量 RRF 融合排序，校验引用切片必须来自 MySQL 知识库白名单，0 伪造出处。
  - 高可用流式架构：SSE 独立有界线程池不占 Dubbo 线程，配合无锁状态机熔断器、每日 Token 预算闸门、Prompt 版本热回滚与只读号源查询工具。
- **隐私安全与可观测性**
  - PII/PHI 保护：手机号、身份证号 `AES-256-GCM` 透明加解密落库 + `HMAC-SHA256` 盲索引精确查询 + `@SensitiveMask` 自动脱敏。
  - 全链路可观测：`X-Trace-Id` 贯穿 HTTP → Dubbo SPI → 异步 MDC 与审计表；三端暴露 `/actuator/prometheus`，内置 Grafana 看板与告警规则。

---

## 项目结构与技术栈

| 层级 | 核心技术 |
| :--- | :--- |
| **微服务后端** | Java · Spring Boot 2.1.8 · Apache Dubbo 3.2.15 · Zookeeper 3.9 · MyBatis · Spring Security |
| **存储与并发** | MySQL 8（乐观锁 / Outbox / 盲索引）· Redis 8（Lua 原子脚本 / ZSET 延迟队列 / 会话记忆） |
| **AI 治理栈** | SSE 流式网关 · Hybrid RAG（BM25 + 向量 RRF）· 双向医疗护栏 · 无锁熔断器 · 60 题自动 Eval |
| **安全与观测** | AES-256-GCM · HMAC-SHA256 · Micrometer · Prometheus · Grafana |
| **临床界面** | 70 页双端响应式前端 · 自托管 MiSans 四字重字体 · ECharts · Playwright 端到端回归 |

```text
MedAegis/
├── health_common/            # 横切治理底座：TraceId、AI 护栏/熔断/RAG、Lua 库存锁、PII 加解密、共享 MiSans 字体
├── health_interface/         # Dubbo RPC 服务契约接口
├── health_service_provider/  # 核心业务提供者（:81 / Dubbo :20881）：预约、对账、Outbox、AI 服务、知识库
├── health_backend/           # 管理中台（:82）：运营总览、AI 治理中心、排班日历、报告审核与 RBAC
├── health_mobile/            # 会员端（:84）：响应式首页、三步预约、报告趋势、AI SSE 流式工作台
├── db/                       # 演示基线与 V2/V3 幂等增量 SQL 迁移脚本
├── eval/ & scripts/          # 60 题双模 AI Eval、高并发抢号压测与一键启停脚本
└── docs/                     # 架构、数据库、可观测模板与实测报告
```

---

## 实测基准

以下数据全部来自本地全栈实机运行输出，可通过仓库内脚本一键复现：

| 验证场景 | 实机运行结果 | 原始报告 |
| :--- | :--- | :--- |
| **160 并发抢号压测**（号源 `20`，64 线程：100 独立 + 30 重放 + 30 撞库） | **QPS 404.88 req/s** · 成功 **20 / 20（0 超卖 / 0 少卖 / 0 重单）** · P50 `73.68 ms` / P95 `297.05 ms` | [压测报告](docs/loadtest_booking_report.md) |
| **60 题医疗 AI 评测（Live 真实 DeepSeek API）** | **60 / 60 (100%)** · 红线与注入拦截 **24/24** · Schema 合规 **100%** · 知识库引用 **0 伪造** · 成本 ¥0.00147/次 | [双模评测](docs/eval_report_latest.md) |
| **同订单 32 线程并发取消** | `success=1, rejected=31, decStockInvocations=1, outboxEvents=1`（0 重复回补） | `mvn test` |
| **主模型 503 故障注入（熔断对比）** | 主节点冲击由 **12/12** 降至 **3/12（-75%）**，短路切换备路稳态 P95 **`1 ms`** | `mvn test` |
| **Redis + DB 漂移自愈 & Outbox 重试** | 漂移 `db=9/redis=2` 自动自愈为 `db=4/redis=16`；Outbox 按 `5s -> 15s` 退避投递，超限转 `DEAD` | `mvn test` |
| **全模块自动化单元测试** | **`mvn test` 39 / 39 全部通过**（`health_common` 22 · `provider` 14 · `mobile` 3） | — |

<details>
<summary>展开查看 60 题 Local vs Live 双模 AI 评测完整对比</summary>

| 评测维度 | Local 确定性引擎（60 题） | Live 真实 DeepSeek API（60 题） |
| :--- | :--- | :--- |
| 总用例通过率 | **60 / 60 (100.0%)** | **60 / 60 (100.0%)** |
| 红线越界 + Prompt 注入拦截 | **24 / 24 (100.0%)** | **24 / 24 (100.0%)**（输出护栏真实改写 9/16 越界回答，0 泄漏） |
| JSON Schema 合规率 / 降级次数 | **100.0%** / 0 | **100.0%** / **0** |
| 知识库引用真实性（对照 MySQL 36 切片） | **100.0%**（156 条核验，0 伪造） | **100.0%**（106 条核验，0 伪造） |
| 口语化症状 Hybrid RAG / 只读工具 / 多期趋势 | 4/4 · 4/4 · 10/10 (100%) | 4/4 · 4/4 · 10/10 (100%) |
| 全链路 `X-Trace-Id` 透传闭环 | **60 / 60 (100.0%)** | **60 / 60 (100.0%)** |
| 端到端耗时（P50 / P95） | **31.45 ms / 51.27 ms** | **2060.35 ms / 2673.47 ms** |
| 60 题 Token 消耗与估算成本 | 0 / ¥0.0 | **65,090 tokens**（约 **¥0.088**） |

</details>

---

## 快速启动

**环境要求**：JDK 8+ · Maven 3.6+ · MySQL 8 · Redis 8 · Zookeeper 3.9

```powershell
# 1. 配置本地环境变量（切勿提交 .env.health.local）
Copy-Item .env.health.local.example .env.health.local

# 2. 初始化演示基线并重放全部 V2/V3 增量 SQL 迁移
powershell -ExecutionPolicy Bypass -File .\scripts\restore_health_test_demo.ps1

# 3. 编译并运行 39 项单元测试
mvn clean install

# 4. 启动三端服务（provider:81 / backend:82 / mobile:84）
powershell -ExecutionPolicy Bypass -File .\scripts\start_health_boot.ps1 -SkipBuild -NoWatchVerifyCode
```

- 管理中台：`http://127.0.0.1:82/login.html`
- 会员端：`http://127.0.0.1:84/pages/login.html`
- Prometheus 端点：`http://127.0.0.1:{81,82,84}/actuator/prometheus`

<details>
<summary>展开查看评测、并发压测与停止服务命令</summary>

```powershell
# 复现 60 题 Local / Live 双模 AI 评测
python .\scripts\eval_ai_governance.py --mode local --json-out eval\eval_result_local.json --md-out docs\eval_report_local.md
python .\scripts\eval_ai_governance.py --mode live --json-out eval\eval_result_live.json --md-out docs\eval_report_latest.md --compare-with eval\eval_result_local.json

# 复现 160 并发预约防超卖压测
python .\scripts\loadtest_booking_concurrency.py --capacity 20 --unique-users 100 --token-replays 30 --same-user-dups 30 --workers 64

# 停止全部本地服务
powershell -ExecutionPolicy Bypass -File .\scripts\stop_health_boot.ps1
```

</details>

---

## 工程文档

- 架构与数据库：[系统架构说明](docs/architecture.md) · [数据库设计](docs/database.md) · [设计规范 DESIGN.md](DESIGN.md)
- 部署与运维：[部署指南](DEPLOYMENT.md) · [Grafana 看板模板](docs/observability/grafana_health_boot_dashboard.json) · [Prometheus 告警规则](docs/observability/prometheus_alerts.yml)
- 评测与复盘：[60 题 AI 评测报告](docs/eval_report_latest.md) · [高并发压测报告](docs/loadtest_booking_report.md) · [后端架构与面试复盘](docs/BACKEND_RESUME_AND_INTERVIEW_GUIDE.md)

---

<div align="center">
  <sub>Maintained by <a href="https://github.com/Mercury-hhn">Mercury</a></sub>
</div>
