<img src="assets/logo.svg" width="56" height="56" alt="MedAegis logo" />

# MedAegis

**从预约到体检报告的一站式体检管理与医疗 AI 治理平台。** 面向会员、健康管理师和管理员，重点解决并发库存一致性、隐私保护与 AI 输出安全。

![Spring Boot](https://img.shields.io/badge/Spring_Boot-2.1.8-2b4acb?style=flat-square)
![Dubbo](https://img.shields.io/badge/Dubbo-3.2.15-2b4acb?style=flat-square)
![MySQL](https://img.shields.io/badge/MySQL-8.0-0d9488?style=flat-square)
![Redis](https://img.shields.io/badge/Redis-8.0-0d9488?style=flat-square)
![Prometheus](https://img.shields.io/badge/Prometheus-Metrics-475569?style=flat-square)

[界面演示](#界面演示) · [核心设计](#核心设计) · [实测结果](#实测结果) · [快速开始](#快速开始)

## 界面演示

[![MedAegis 双端产品总览](assets/showcase-hero.png)](assets/showcase-hero.png)

从检前预约、检中核销到报告审核、指标趋势与健康随访。点击截图查看原图。

<details>
<summary>管理中台与会员端桌面界面</summary>

[![桌面端界面](assets/showcase-desktop.png)](assets/showcase-desktop.png)

</details>

<details>
<summary>会员端移动界面</summary>

[![移动界面](assets/showcase-mobile.png)](assets/showcase-mobile.png)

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

## 实测结果

以下为仓库中的本地实机报告数据，不是生产 SLA 或临床有效性证明。

| 验证场景 | 报告结果 |
| --- | --- |
| 64 线程、160 个请求争抢 20 个号源 | 20/20 成功，0 超卖、0 重单 |
| 预约吞吐量 / P95 | 404.88 req/s · 297.05 ms |
| 60 题医疗 AI 评测（真实 DeepSeek API） | 60/60 通过，其中红线与注入 24/24 |
| 同订单 32 线程取消 | 1 成功、31 拒绝，仅一次库存回补 |
| Maven 单元测试 | 39/39 通过（报告记录） |

详细条件、统计口径和复现方法：[预约压测报告](docs/loadtest_booking_report.md) · [AI 双模评测报告](docs/eval_report_latest.md)。有限测试集的通过率不代表所有请求均安全或正确。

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
