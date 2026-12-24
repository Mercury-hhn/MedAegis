<p align="center"><img src="assets/logo.svg" width="68" height="68" alt="MedAegis logo" /></p>

<h1 align="center">MedAegis</h1>

<p align="center"><strong>让预约、报告与健康管理在一个平台上闭环</strong><br />库存一致性 · 医疗 AI 治理 · 隐私与追踪</p>

<p align="center">
  <img src="https://img.shields.io/badge/Spring_Boot-2.1.8-2b4acb?style=flat-square&logo=springboot&logoColor=white" alt="Spring Boot" />
  <img src="https://img.shields.io/badge/Dubbo-3.2.15-2b4acb?style=flat-square" alt="Dubbo" />
  <img src="https://img.shields.io/badge/Redis-8.0-0d9488?style=flat-square&logo=redis&logoColor=white" alt="Redis" />
  <img src="https://img.shields.io/badge/MySQL-8.0-0d9488?style=flat-square&logo=mysql&logoColor=white" alt="MySQL" />
</p>

<p align="center">
  <a href="#实测结果">实测结果</a> ·
  <a href="#快速开始">快速开始</a> ·
  <a href="#核心设计">架构</a> ·
  <a href="#工程文档">工程文档</a>
</p>

<p align="center">
  <a href="assets/showcase-hero.png"><img src="assets/showcase-hero.png" alt="MedAegis 管理工作台与移动会员端" width="96%" /></a>
</p>
<p align="center"><sub>管理中台与会员端 · 本地演示界面</sub></p>

---

## 实测结果

<table>
<tr><td width="33%" align="center"><b>404.88 req/s</b><br/><sub>预约吞吐量</sub></td><td width="33%" align="center"><b>0 超卖 / 0 重单</b><br/><sub>64 线程 · 160 请求 · 20 号源</sub></td><td width="33%" align="center"><b>60/60</b><br/><sub>医疗 AI 评测（Live）</sub></td></tr>
</table>

以下为仓库中的本地实机报告数据，不是生产 SLA 或临床有效性证明。

| 验证场景 | 报告结果 |
| --- | --- |
| 64 线程、160 个请求争抢 20 个号源 | 20/20 成功，0 超卖、0 重单 |
| 预约吞吐量 / P95 | 404.88 req/s · 297.05 ms |
| 60 题医疗 AI 评测（真实 DeepSeek API） | 60/60 通过，其中红线与注入 24/24 |
| 同订单 32 线程取消 | 1 成功、31 拒绝，仅一次库存回补 |
| Maven 单元测试 | 39/39 通过（报告记录） |

详细条件、统计口径和复现方法：[预约压测报告](docs/loadtest_booking_report.md) · [AI 双模评测报告](docs/eval_report_latest.md)。有限测试集的通过率不代表所有请求均安全或正确。

## 产品演示

### 预约与管理

<p align="center">
  <a href="assets/admin-overview.png"><img src="assets/admin-overview.png" alt="管理员工作台" width="100%" /></a>
</p>

<p align="center">
  <a href="assets/admin-ordersetting.png"><img src="assets/admin-ordersetting.png" alt="排班及号源管理" width="100%" /></a>
</p>

### 会员移动端

<p align="center">
  <a href="assets/member-home-mobile.png"><img width="30%" src="assets/member-home-mobile.png" alt="会员首页" /></a>
  <a href="assets/member-order-step2.png"><img width="30%" src="assets/member-order-step2.png" alt="预约流程" /></a>
  <a href="assets/member-report-detail.png"><img width="30%" src="assets/member-report-detail.png" alt="报告详情" /></a>
</p>
<p align="center"><sub>会员首页 · 预约 · 体检报告（点击查看原图）</sub></p>

<details>
<summary>更多界面：AI 治理、健康问答及全端概览</summary>

![AI 管理](assets/admin-ai-governance.png)

![登录](assets/admin-login.png)

![会员宽屏](assets/member-home-desktop.png)

<p align="center"><img src="assets/member-ai-toolcard.png" width="44%" alt="会员端 AI 工具卡片" /></p>

![桌面全览](assets/showcase-desktop.png)

![移动端全览](assets/showcase-mobile.png)

</details>

## 核心设计

- **预约库存一致性**：Redis + Lua 原子预扣及幂等令牌，MySQL 条件更新兜底；订单锁防止取消时重复回补，Outbox 和定时对账处理异步一致性。
- **医疗 AI 治理**：输入注入防护、输出诊疗红线检查、Hybrid RAG、可审计引用；SSE、有界线程池、熔断、Token 预算与 Prompt 版本管理。项目定位为健康科普辅助，不替代医生诊断或治疗。
- **隐私与可观测**：敏感字段 AES-256-GCM 加密、HMAC-SHA256 盲索引与响应脱敏；Trace ID 贯穿 HTTP、Dubbo、异步执行及审计，Prometheus 收集指标。

```mermaid
flowchart LR
    A["会员 / 管理中台"] --> B["HTTP → Dubbo"]
    B --> C["预约服务"]
    C --> D["Redis + Lua 预扣"]
    C --> E["MySQL 条件更新"]
    C --> F["Outbox / 对账"]
    B --> G["AI 治理 + RAG"]
    B --> H["Trace ID / Prometheus"]
```

## 快速开始

Windows PowerShell 本地演示环境：JDK 8+ · Maven 3.6+ · MySQL 8 · Redis 8 · Zookeeper 3.9。

```powershell
Copy-Item .env.health.local.example .env.health.local
# 按模板配置本地测试环境；不要写入生产库或提交密钥
.\scripts\restore_health_test_demo.ps1
mvn clean install
.\scripts\start_health_boot.ps1 -SkipBuild -NoWatchVerifyCode
```

- 管理端：http://127.0.0.1:82/login.html
- 会员端：http://127.0.0.1:84/pages/login.html
- 服务提供者端口：81

<details>
<summary>压测与评测复现</summary>

```powershell
python .\scripts\eval_ai_governance.py --mode local
python .\scripts\eval_ai_governance.py --mode live
python .\scripts\loadtest_booking_concurrency.py --capacity 20 --unique-users 100 --token-replays 30 --same-user-dups 30 --workers 64
.\scripts\stop_health_boot.ps1
```

Live 模式需有效模型配置。仅在隔离测试库运行压测。

</details>

## 工程文档

- [系统架构](docs/architecture.md) · [数据库设计](docs/database.md) · [部署指南](DEPLOYMENT.md)
- [设计规范](DESIGN.md) · [Grafana 看板](docs/observability/grafana_health_boot_dashboard.json) · [Prometheus 告警](docs/observability/prometheus_alerts.yml)
- [原版完整 README（详细指标、模块结构与评测明细）](https://github.com/Mercury-hhn/MedAegis/blob/72cf16ae5289cd96ac7f0f97f10ec759129c7211/README.md)

由 [Mercury](https://github.com/Mercury-hhn) 维护。
