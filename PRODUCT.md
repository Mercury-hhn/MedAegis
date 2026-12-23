# Product

<!-- impeccable:product-schema 1 -->

## Platform

web

## Users

- **体检会员与家属（移动端 H5 `health_mobile :84`）**：在手机或电脑浏览器中浏览体检套餐、抢约热门日期号源、查看历年体检报告与多期指标趋势、使用 AI 助手做体检指标科普解读与复查准备。
- **医疗后台管理员与健康管理师（管理端 `health_backend :82`）**：日常高频操作预约排班与号源校准、审核体检报告与健康建议、跟进随访工作台、治理 AI 提示词版本/敏感词/知识库切片与调用审计大盘。

## Product Purpose

将“预约—体检—报告—多期趋势—AI 合规科普—随访干预”打通为一个可靠、安静、低认知负担的体检医疗业务平台。成功标准是：会员能在手机端零误操作完成抢号、改期/取消与异常指标自查；管理员能在桌面端高效扫描密集数据表、排查全链路 AI 审计日志与一键完成号源对账。

## Positioning

区别于普通模板化体检管理系统：后端具备高并发防超卖与定时库存对账自愈、双向医疗合规 AI 护栏（0 红线泄漏 + 0 幻觉引用）、全链路 `X-Trace-Id` 追踪与 Prometheus 可观测性；前端以“临床静谧青”工具型界面承载高信任医疗数据与受控只读 AI 交互，绝不制造浮夸营销感。

## Operating Context

- **移动端会员端（`:84`）**：32 个静态多页 Vue 2 + Axios 页面，高频在手机竖屏（390px）与平板/桌面浏览器查看，需在医院候诊、通勤或家中单手快速操作。
- **桌面端管理后台（`:82`）**：37 个静态多页 Vue 2 + ElementUI + ECharts 页面，采用“顶栏 + 左侧导航 + 同源 iframe 业务工作区”架构，在 1280px–1920px 桌面显示器长时间连续办公。
- **网络与环境约束**：部署于本地/内网或国内网络环境，严禁依赖 Google Fonts 等境外阻塞 CDN；静态资源须离线自洽、零首屏阻塞。

## Capabilities and Constraints

- 必须 100% 兼容现有 Spring Boot 2.1.8 + Vue 2 + ElementUI + Axios 多页架构与后端 REST/SSE 接口，不迁移至 SPA/Vue 3。
- 医疗 AI 界面必须清晰呈现非诊疗免责声明、知识库真实来源引用、红线拦截状态与受控只读工具确认卡片（严禁暗示 AI 可自动代下单或下诊断结论）。
- 预约界面必须明确表达一次性幂等令牌防重、余号状态与失败恢复引导，严禁暴露生硬内部异常码。

## Brand Commitments

- **产品名称**：体检预约与报告管理系统（`Health Boot`）
- **品牌性格**：克制、专业、可信赖、清晰高效（临床办公桌质感，而非营销落地页或科技霓虹风）。
- **核心识别色**：临床深青绿 `#0f6d6f`（深墨青文字 `#163236`、纯净中性灰白底色 `#f4f7f6`）。

## Evidence on Hand

- 后端全量接口与实测报告：[README.md](README.md)、[docs/eval_report_latest.md](docs/eval_report_latest.md)、[docs/loadtest_booking_report.md](docs/loadtest_booking_report.md)
- 现有全站 69 个页面（管理端 37 页、移动端 32 页）与公共样式：`admin-shell-rebuild.css`、`admin-embedded.css`、`admin-theme.css`、`admin-login-rebuild.css`、`mobile-rebuild.css`、`member-workbench.css`。
- 无外部品牌插画或付费字体授权，所有图标使用现有 `Font Awesome` 或简洁语义 SVG，字体使用本地系统 CJK 无衬线字体栈。

## Product Principles

1. **临床精度优先于视觉装饰**：数据表格、体检指标数值、风险状态与操作按钮一目了然，拒绝光晕、渐变文字和无意义眉标。
2. **医疗安全边界可见且克制**：AI 免责声明、红线改写提示、人工确认写操作与预约防重状态清晰可读、语气平稳不制造焦虑。
3. **双端同源、按场景调密度**：移动端与后台共享同一套临床青绿 Token 与交互文法，仅按“单手操作”与“高密度办公”区分信息密度。
4. **离线零阻塞与原生语义**：零外网阻塞字体请求，优先使用原生语义控件并保证键盘与屏幕阅读器完整可达。

## Accessibility & Inclusion

- 遵循 **WCAG 2.1 AA** 标准：正文及占位符对比度 ≥ 4.5:1，大号标题与关键控件边框 ≥ 3:1。
- 所有交互元素提供清晰 `:focus-visible` 焦点环；AI 流式回答与关键表单校验通过 `aria-live="polite"` / `role="alert"` 播报；尊重 `prefers-reduced-motion: reduce` 并对触屏设备屏蔽粘滞 hover。
