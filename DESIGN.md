---
name: Health Boot Flagship Design System v5
description: Precision Clinical Craft — 对标 Stripe / Apple Health / ByteDance Arco Design，深靛蓝、临床青玉与冷瓷云白 + 定制医疗视觉资产的全站 70 页旗舰设计体系
colors:
  cobalt-indigo: "#2b4acb"
  cobalt-indigo-hover: "#213ba8"
  cobalt-indigo-active: "#1a2f8a"
  cobalt-indigo-soft: "#eef2ff"
  obsidian-navy: "#0c1b36"
  clinical-jade: "#0d9488"
  clinical-jade-soft: "#e6f7f5"
  canvas-alabaster: "#f3f5fa"
  surface-white: "#ffffff"
  surface-subtle: "#f8f9fc"
  ink-primary: "#0c1527"
  ink-secondary: "#435068"
  ink-muted: "#647188"
  border-hairline: "#e5e9f2"
  border-strong: "#cdd5e3"
  semantic-success: "#0d7a5f"
  semantic-success-soft: "#e9f8f3"
  semantic-warning: "#b45309"
  semantic-warning-soft: "#fef6e7"
  semantic-danger: "#be123c"
  semantic-danger-soft: "#fff0f3"
  semantic-violet: "#5b45d8"
  semantic-violet-soft: "#f2effe"
typography:
  page-title:
    fontFamily: "-apple-system, BlinkMacSystemFont, 'SF Pro Text', 'PingFang SC', 'Hiragino Sans GB', 'Microsoft YaHei', 'Noto Sans SC', sans-serif"
    fontSize: "1.5rem"
    fontWeight: 800
    lineHeight: 1.25
    letterSpacing: "-0.025em"
  section-title:
    fontFamily: "-apple-system, BlinkMacSystemFont, 'SF Pro Text', 'PingFang SC', 'Hiragino Sans GB', 'Microsoft YaHei', 'Noto Sans SC', sans-serif"
    fontSize: "1.0625rem"
    fontWeight: 800
    lineHeight: 1.32
    letterSpacing: "-0.02em"
  card-title:
    fontFamily: "-apple-system, BlinkMacSystemFont, 'SF Pro Text', 'PingFang SC', 'Hiragino Sans GB', 'Microsoft YaHei', 'Noto Sans SC', sans-serif"
    fontSize: "1rem"
    fontWeight: 700
    lineHeight: 1.35
  body:
    fontFamily: "-apple-system, BlinkMacSystemFont, 'SF Pro Text', 'PingFang SC', 'Hiragino Sans GB', 'Microsoft YaHei', 'Noto Sans SC', sans-serif"
    fontSize: "0.9375rem"
    fontWeight: 400
    lineHeight: 1.6
  body-sm:
    fontFamily: "-apple-system, BlinkMacSystemFont, 'SF Pro Text', 'PingFang SC', 'Hiragino Sans GB', 'Microsoft YaHei', 'Noto Sans SC', sans-serif"
    fontSize: "0.875rem"
    fontWeight: 400
    lineHeight: 1.55
  label:
    fontFamily: "-apple-system, BlinkMacSystemFont, 'SF Pro Text', 'PingFang SC', 'Hiragino Sans GB', 'Microsoft YaHei', 'Noto Sans SC', sans-serif"
    fontSize: "0.8125rem"
    fontWeight: 600
    lineHeight: 1.45
  caption:
    fontFamily: "-apple-system, BlinkMacSystemFont, 'SF Pro Text', 'PingFang SC', 'Hiragino Sans GB', 'Microsoft YaHei', 'Noto Sans SC', sans-serif"
    fontSize: "0.75rem"
    fontWeight: 500
    lineHeight: 1.4
  data-mono:
    fontFamily: "'JetBrains Mono', 'SF Mono', 'Cascadia Mono', ui-monospace, Consolas, monospace"
    fontSize: "0.8125rem"
    fontWeight: 500
    lineHeight: 1.45
    fontFeature: "'tnum' 1"
rounded:
  xs: "6px"
  sm: "8px"
  control: "10px"
  card: "16px"
  panel: "20px"
  pill: "999px"
spacing:
  xs: "4px"
  sm: "8px"
  md: "16px"
  lg: "24px"
  xl: "32px"
components:
  button-primary:
    backgroundColor: "{colors.cobalt-indigo}"
    textColor: "{colors.surface-white}"
    rounded: "{rounded.control}"
    padding: "9px 18px"
    height: "40px"
  button-primary-hover:
    backgroundColor: "{colors.cobalt-indigo-hover}"
  button-secondary:
    backgroundColor: "{colors.surface-white}"
    textColor: "{colors.ink-primary}"
    rounded: "{rounded.control}"
    padding: "9px 16px"
    height: "40px"
  input-field:
    backgroundColor: "{colors.surface-subtle}"
    textColor: "{colors.ink-primary}"
    rounded: "{rounded.control}"
    padding: "0 12px"
    height: "40px"
  surface-card:
    backgroundColor: "{colors.surface-white}"
    textColor: "{colors.ink-primary}"
    rounded: "{rounded.card}"
    padding: "18px"
  status-chip:
    backgroundColor: "{colors.cobalt-indigo-soft}"
    textColor: "{colors.cobalt-indigo}"
    rounded: "{rounded.pill}"
    padding: "4px 10px"
---

# Design System: Health Boot Flagship Design System v5

<!-- impeccable:design-map -->
Name: Health Boot Flagship Design System v5
Colors: primary: cobalt-indigo #2b4acb; neutral: canvas-alabaster #f3f5fa; danger: semantic-danger #be123c
Fonts: SF Pro Text, PingFang SC (page-title, section-title, card-title, body, body-sm, label, caption); JetBrains Mono (data-mono)
Type sizes: page-title 1.5rem, section-title 1.0625rem, card-title 1rem, body 0.9375rem, body-sm 0.875rem, label 0.8125rem, caption 0.75rem, data-mono 0.8125rem
Spacing: xs 4px, sm 8px, md 16px, lg 24px, xl 32px
Radius: xs 6px, sm 8px, control 10px, card 16px, panel 20px, pill 999px
North Star: "Precision Clinical Craft（Stripe × Apple Health × Arco Design 高端智慧医疗旗舰体系）"
Elevation:
- Card Ring & Ambient Depth（常规卡片）：box-shadow: 0 0 0 1px rgba(12, 21, 39, 0.055), 0 2px 4px rgba(12, 21, 39, 0.03), 0 12px 28px -12px rgba(12, 21, 39, 0.085); border: none;
- Elevated Overlay（浮层/命令面板/抽屉）：box-shadow: 0 0 0 1px rgba(12, 21, 39, 0.07), 0 12px 32px -8px rgba(12, 21, 39, 0.16);
- Focus Ring（键盘焦点）：outline: 2px solid #2b4acb; outline-offset: 2px; box-shadow: 0 0 0 3px rgba(43, 74, 203, 0.22);
Don't:
- Don't 在管理端表格单元格中保留 2018 ElementUI 实心刺眼大红/大蓝砖块按钮，统一使用 Arco 轻胶囊文字操作态。
- Don't 在移动端高频预约/指标切换场景堆砌原生简陋 `<select>` 下拉框或无视觉封面的白板套餐卡片。
- Don't 混用 1px 硬描边与大阴影形成双层幽灵卡片，或引入外网阻塞字体 `@import`。
Do:
- Do 双端统一采用深靛蓝 `#2b4acb`、深邃黑曜靛 `#0c1b36`、临床青玉 `#0d9488` 与冷瓷云白 `#f3f5fa` 令牌体系。
- Do 在管理端默认提供《临床运营与 AI 治理总览工作台》+ `Ctrl+K` 命令面板；在移动端融入定制高清医疗视觉资产、实时达标率环形仪表、水平日历条、视觉参考区间条与 VisionOS 质感 AI 助手球体。
- Do 全部数值、差值、余号容量与响应毫秒数强制开启 `font-variant-numeric: tabular-nums`。
Components (5): Primary Button, Secondary Button, Clinical Input, Porcelain Card, Clinical Status Pill
Map: health_backend/src/main/resources/static/css/hb-design-tokens.css
Map: health_mobile/src/main/resources/static/css/hb-design-tokens.css
Map: PRODUCT.md
Map: DESIGN.md
Full: .impeccable/design-full.md (read a section when you need its detail)
