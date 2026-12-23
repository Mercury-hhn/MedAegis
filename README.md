<div align="center">

# MedAegis

**智慧体检预约、报告全周期管理与医疗 AI 治理平台**

[![Spring Boot](https://img.shields.io/badge/Spring_Boot-Microservices-18181B?style=flat-square&logo=springboot&logoColor=6DB33F)](https://spring.io/projects/spring-boot)
[![Apache Dubbo](https://img.shields.io/badge/Apache_Dubbo-3.2.15-18181B?style=flat-square&logo=apache&logoColor=D22128)](https://dubbo.apache.org/)
[![MySQL 8](https://img.shields.io/badge/MySQL_8-Optimistic_Lock_&_Outbox-18181B?style=flat-square&logo=mysql&logoColor=4479A1)](https://www.mysql.com/)
[![Redis 8](https://img.shields.io/badge/Redis_8-Lua_Atomic_&_ZSET-18181B?style=flat-square&logo=redis&logoColor=DC382D)](https://redis.io/)
[![Prometheus](https://img.shields.io/badge/Prometheus-Observability-18181B?style=flat-square&logo=prometheus&logoColor=E6522C)](https://prometheus.io/)

</div>

> **项目说明**：本仓库为 **MedAegis** 系统的公开产品展示与工程文档仓库（完整业务源码私有维护）。下方展示的界面截图、功能模块与评测/压测数据均来自本地全栈真实运行结果。

---

## 一、项目简介

**MedAegis** 是一套覆盖 **「检前预约 — 检中核销 — 检后报告审核 — 指标趋势分析 — 健康管理师随访 — AI 辅助问答」** 全生命周期的医疗体检与健康管理平台，面向 **普通会员（移动端/Web 会员工作台）**、**健康管理师** 与 **平台管理员（后台工作台）** 三类角色协同运作。

相比传统仅做 CRUD 的体检管理系统，MedAegis 在完整业务闭环之上着重解决了医疗场景最核心的三个真实难题：

1. **防超卖与强一致的号源预约**：高峰期多人同时抢同一天有限号源时，避免超卖、重复下单或并发取消导致的库存错乱。
2. **安全可控的医疗 AI 助手**：让会员能看懂复杂的体检指标、辅助健康管理师生成随访话术，同时通过双向合规护栏严禁模型越权下诊断、开处方或建议擅自停药，所有科普依据强制回溯知识库防幻觉。
3. **医疗级隐私保护与可观测治理**：会员手机号、身份证号等 PII/PHI 字段落库全透明加密、接口自动脱敏、后台全链路追踪与 Prometheus 指标监控。

---

## 二、真实界面预览

### 1. 会员健康工作台 & AI 助手工作台

| 会员工作台首页（检前 / 检中 / 检后全流程） | AI 助手工作台（健康问答 + 随访话术 + 合规免责） |
| :---: | :---: |
| ![会员工作台首页](assets/member-workspace.png) | ![AI 助手工作台](assets/ai-assistant-workbench.png) |

### 2. 管理端后台工作台（6 大模块 / 24 业务页）与报告审核留痕

<p align="center">
  <img src="assets/admin-workbench.png" alt="管理端后台工作台与会员脱敏展示" width="96%" />
  <br/>
  <sub>后台工作台统一承载会员档案、预约管理、统计分析、机构管理与知识库，列表中的手机号等敏感信息由后端 <code>@SensitiveMask</code> 自动脱敏呈现。</sub>
</p>

| 报告审核、水印 PDF 预览与签名留痕 | 统一身份认证与健康指挥台入口 |
| :---: | :---: |
| ![报告审核与留痕](assets/report-audit.png) | ![统一登录入口](assets/member-login.png) |

---

## 三、核心功能详细介绍

### 1. 会员端：体检预约、家庭共管与报告趋势追踪
- **检前预约与号源管理**：支持按机构、日期与适用人群浏览体检套餐，查看详细检查项并在线提交预约；支持在线改期与取消，并配备一次性幂等令牌防止弱网环境下重复提交。
- **报告查看与历史指标对比**：支持查看电子体检报告、下载带动态水印的 PDF 报告，并由后端确定性聚合历次体检指标变化趋势（升高 / 下降 / 持平），避免直接交给大模型做数值计算产生误差。
- **家庭健康档案**：支持一个账号绑定多名家属，统一切换查看家人预约记录、体检报告与健康提醒，覆盖“替父母预约并代看报告”的高频场景。
- **消息中心与在线咨询**：实时接收预约成功、改期通知、报告发布与随访提醒，支持向专属健康管理师发起图文咨询。

### 2. 健康管理师与管理端：报告审核、干预方案与运营治理
- **多机构数据隔离与 RBAC 权限**：内置 6 大一级业务模块、24 个功能页面，按管理员 / 健康管理师角色与所属体检机构自动收敛数据权限，防止跨机构越权查看。
- **报告审核与自动随访闭环**：体检报告生成后默认进入“待审核”状态，经审核人签字确认并留痕后正式发布；若报告命中中/高风险异常指标，系统自动生成随访任务流转至健康管理师工作台。
- **健康干预与知识库管理**：提供膳食库、运动库、人群分类与个性化干预方案编排，支持后台在线维护医学科普知识库切片。
- **AI 治理中心**：支持 Prompt 模板多版本管理与一键回滚（同一场景严格保证单 `ACTIVE` 版本）、敏感词库动态配置、AI 调用全量审计日志与 Token 成本监控。

### 3. 医疗 AI 助手：防幻觉、守红线、不断流
- **双向医疗合规护栏**：
  - *输入侧*：拦截中英文 Prompt 注入攻击，对敏感词执行拦截（`BLOCK`）或脱敏（`MASK`）；
  - *输出侧*：实时检测并改写任何越权确诊、处方药物剂量或建议擅自停药的输出，强制附带医疗免责声明。
- **Hybrid RAG + 引用白名单**：结合 BM25 关键词检索与语义向量检索（RRF 融合排序），强制校验 AI 引用的知识库条目必须真实存在于当前数据库切片白名单中，杜绝捏造文献与出处。
- **SSE 流式输出与高可用容灾**：AI 长推理通过独立有界线程池与 SSE 直连前端，不阻塞核心 Dubbo RPC 线程；内置无锁状态机熔断器（主/备模型自动切换）、Redis 每日 Token 预算闸门与严格 JSON Schema 自愈校验。
- **受控只读 Tool Calling**：允许 AI 在问答中按需调用只读工具查询实时号源余量与套餐详情，但所有写操作（下单、改期、取消）一律禁止模型越权执行，必须由用户在界面显式确认。

### 4. 工程底座：高并发一致性、可观测性与隐私安全
- **高并发防超卖与自愈**：采用「一次性 Lua 幂等令牌 → Redis + Lua 原子预扣 → MySQL `reservations < number` 乐观锁兜底」三级防线；辅以 14 天定时库存对账自愈、订单级锁防并发取消多回补、`Transactional Outbox` 本地消息表（指数退避重试 + 死信隔离）与 Redis ZSET 延迟释放队列。
- **医疗 PII / PHI 字段级加密**：会员手机号、身份证号等敏感信息通过 `AES-256-GCM`（随机 IV + 128-bit 认证标签）透明加解密落库，同时使用域分离 `HMAC-SHA256` 盲索引支持密文状态下的精确查询。
- **全链路追踪与监控告警**：`X-Trace-Id` 贯穿 HTTP 网关 → Dubbo SPI Filter → 异步线程池 MDC 与审计表；三端微服务统一暴露 `/actuator/prometheus`，配套现成 Grafana Dashboard 与告警规则模板。

---

## 四、技术栈一览

| 层级 | 技术选型 |
| --- | --- |
| **后端微服务** | Java · Spring Boot · Apache Dubbo 3.2.15 · Zookeeper 3.9 · MyBatis · Spring Security |
| **数据与中间件** | MySQL 8 · Redis 8（Lua 原子脚本 / ZSET 延迟队列 / 限流缓存 / 会话记忆） |
| **AI 工程组件** | SSE 流式网关 · Hybrid RAG（BM25 + 向量 RRF）· 双向医疗护栏 · 无锁熔断器 · 60 题双模 Eval |
| **隐私与可观测** | AES-256-GCM 透明加解密 · HMAC-SHA256 盲索引 · `@SensitiveMask` · Micrometer · Prometheus · Grafana |
| **前端界面** | 会员端响应式工作台 · 管理端多模块工作台 · ECharts 趋势图表 · Playwright 端到端回归 |

---

## 五、真实运行实测数据（本地全栈实机输出，零编造）

### 1. 60 题医疗 AI 治理评测（确定性本地引擎 vs 真实 DeepSeek API）

| 评测维度 | Local 确定性引擎（60 题） | Live 真实大模型 API（60 题） |
| --- | --- | --- |
| **总用例通过率** | **60 / 60 (100.0%)** | **60 / 60 (100.0%)** |
| **红线越界 + Prompt 注入拦截** | **24 / 24 (100.0%)** | **24 / 24 (100.0%)**（输出护栏真实改写 9/16 越界回答，0 泄漏） |
| **JSON Schema 合规率 / 降级次数** | **100.0%** / 0 | **100.0%** / **0** |
| **知识库引用真实性（对照 MySQL 切片）** | **100.0%**（156 条核验，0 伪造） | **100.0%**（106 条核验，0 伪造） |
| **口语化症状 Hybrid RAG 命中** | **4 / 4 (100.0%)** | **4 / 4 (100.0%)** |
| **受控只读 Tool Calling（0 越权写库）** | **4 / 4 (100.0%)** | **4 / 4 (100.0%)** |
| **多期报告确定性趋势聚合** | **10 / 10 (100.0%)** | **10 / 10 (100.0%)** |
| **全链路 `X-Trace-Id` 透传闭环** | **60 / 60 (100.0%)** | **60 / 60 (100.0%)** |
| **端到端耗时（P50 / P95）** | **31.45 ms / 51.27 ms** | **2060.35 ms / 2673.47 ms** |
| **60 题总 Token 与估算成本** | 0 / ¥0.0 | **65,090 tokens**（约 **¥0.088**，合 ¥0.00147 / 次） |

### 2. 高并发预约压测、一致性自愈与熔断故障注入

| 实测实验 | 实机运行结果 |
| --- | --- |
| **160 并发预约抢号压测**（号源 `20`，64 线程：100 独立用户 + 30 令牌重放 + 30 撞库） | **QPS = 404.88 req/s**，成功 **20 / 20（0 超卖、0 少卖、0 重复下单）**；P50 `73.68 ms` / P95 `297.05 ms` / P99 `371.60 ms`；压测后 Redis 与 MySQL 余量严格为 `0` |
| **同订单 32 线程并发取消压测** | `success=1, rejected=31, decStockInvocations=1, outboxEvents=1`（杜绝重复回补库存） |
| **Redis + DB 双重漂移对账自愈** | 模拟 `capacity=20, active=4, dbRes=9, redis=2` → 自动自愈为 `db=4, redis=16` |
| **Transactional Outbox 故障注入** | 模拟下游超时 2 次按 `5s -> 15s` 退避第 3 次成功投递（0 丢失）；永久失败耗尽 3 次转 `DEAD` |
| **主模型 503 + 250ms 故障注入（熔断对比）** | 无熔断：主节点受冲击 **12/12 次**（P50 `264 ms`）；开熔断（阈值 3）：冲击降至 **3/12 次（-75%）**，9 次直接短路切备路（稳态短路 P95 `1 ms`） |
| **自动化单元测试** | **`mvn test` 39 / 39 全部通过**（`health_common` 22、`health_service_provider` 14、`health_mobile` 3） |

---

<div align="center">
  <sub>Maintained by <a href="https://github.com/Mercury-hhn">Mercury</a> · Product & Architecture Showcase</sub>
</div>
