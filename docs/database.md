# 数据库说明（Health Boot）

## 1. 初始化脚本
- 脚本路径：`db/health_test.sql`
- 默认数据库名：`health_test`

> 说明：`db/health_test.sql` 是“可直接导入”的主脚本；`db/migrations/*.sql` 用于已有数据库的增量升级或启用增强能力。

脚本包含：
- 基础业务表（会员、套餐、预约、订单、权限等）
- 扩展表（家属、人群分类、干预计划/反馈、咨询沟通、收藏、体检报告与版本等）

## 2. 增量脚本（按需执行）

如果你需要启用以下增强能力，请在导入主脚本后按需执行：

- `db/migrations/20260223_health_report_item_and_indicator_trend.sql`：新增 `t_health_report_item`（指标明细/指标级趋势）。
- `db/migrations/20260223_followup_task_and_ai_link.sql`：新增 `t_followup_task`/`t_followup_record`（随访任务工作台与记录）。
- `db/migrations/20260223_health_report_audit_watermark_access_log.sql`：新增 `t_health_report_audit`/`t_health_report_access_log`（审核/签名/水印/访问下载留痕）。
- `db/migrations/20260223_member_message_and_order_upgrade.sql`：旧库升级脚本（新库一般不需要执行，避免重复列/重建表）。
- `db/migrations/20260223_order_suggestion_audit.sql`：订单建议审核字段（A5 建议审核流）。
- `db/migrations/20260223_report_interpretation_and_feedback.sql`：`t_report_interpretation`/`t_report_interpretation_reply`（B5 报告解读与反馈）。

## 3. 关键扩展表（便于答辩快速讲解）

| 表名 | 用途 |
|---|---|
| `t_member_family` | 家庭成员/家属档案 |
| `t_people_class` | 会员人群分类（系统推荐/管理师确认等） |
| `t_intervention_plan` | 会员干预方案（最新版本） |
| `t_intervention_plan_record` | 干预方案历史版本记录 |
| `t_intervention_feedback` | 用户对干预方案的确认/反馈 |
| `t_consult_session` / `t_consult_message` | 用户与管理师/管理员沟通会话与消息 |
| `t_member_setmeal_favorite` | 套餐收藏与推荐闭环基础 |
| `t_health_report` / `t_health_report_version` | 体检报告与版本管理 |
| `t_report_interpretation` / `t_report_interpretation_reply` | 报告解读与反馈（B5） |

## 4. 导入与校验
导入后建议执行：
```sql
SHOW TABLES;
SHOW CREATE TABLE t_people_class;
SHOW CREATE TABLE t_intervention_plan;
SHOW CREATE TABLE t_member_family;
```

如果需要对照代码侧使用情况，优先查看：
- `health_service_provider/src/main/resources/com/healthboot/dao/*.xml`
- `health_service_provider/src/main/java/com/healthboot/dao/*.java`
