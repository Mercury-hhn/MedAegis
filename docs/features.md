# 功能与模块（Health Boot）

本文档用于快速说明“做了什么、在哪里、怎么串起来”，便于论文/答辩定位证据。

## 1. 角色与终端
- **后台管理端（PC）**：`health_backend`（静态管理页 + REST Controller）
- **移动端 H5（会员/家属）**：`health_mobile`（静态页 + REST Controller）
- **业务服务层（Dubbo Provider）**：`health_service_provider`

## 2. 核心闭环（按业务链路）

### 2.1 预约与订单（主流程）
- 后台预约设置、订单管理：`health_backend/src/main/resources/static/pages/ordersetting.html`、`order.html`
- 移动端下单与订单列表：`health_mobile/src/main/resources/static/pages/orderInfo.html`、`orderList.html`
- 取消预约与订单详情：`health_mobile/src/main/resources/static/pages/order_detail.html`、`POST /order/cancel`、`GET /order/detail`
- 服务实现：`health_service_provider/src/main/java/com/healthboot/service/impl/OrderServiceImpl.java`

### 2.2 会员档案 + 家属管理
- 后台会员管理：`health_backend/src/main/resources/static/pages/member.html`
- 移动端家属管理：`health_mobile/src/main/resources/static/pages/family_manage.html`
- 数据表：`t_member`、`t_member_family`

### 2.3 人群分类（PeopleClass）
- 页面：`health_backend/src/main/resources/static/pages/peopleclass.html`
- 数据表：`t_people_class`

### 2.4 干预方案（制定 → 可见 → 反馈）
- 后台干预管理：`health_backend/src/main/resources/static/pages/intervention_control.html`
- 移动端查看/反馈：`health_mobile/src/main/resources/static/pages/intervention_plan.html`
- 数据表：`t_intervention_plan`、`t_intervention_plan_record`、`t_intervention_feedback`

### 2.5 留言沟通（用户 ↔ 管理师/管理员）
- 后台会话管理：`health_backend/src/main/resources/static/pages/consult_manage.html`
- 移动端咨询中心：`health_mobile/src/main/resources/static/pages/consult_center.html`
- 数据表：`t_consult_session`、`t_consult_message`

### 2.6 套餐收藏（收藏 → 推荐/统计）
- 页面：`health_mobile/src/main/resources/static/pages/favorite_list.html`
- 数据表：`t_member_setmeal_favorite`

### 2.7 消息中心（站内消息）
- 页面：`health_mobile/src/main/resources/static/pages/message_center.html`
- 接口：`POST /message/myList`、`POST /message/markRead`、`POST /message/markAllRead`
- 数据表：`t_member_message`

### 2.8 报告 PDF + 趋势对比
- PDF：`GET /health_report/pdf` + `health_mobile/src/main/resources/static/pages/health_report_pdf.html`
- 趋势：`POST /health_report/trend` + `health_mobile/src/main/resources/static/pages/health_report_trend.html`

### 2.9 健康档案（趋势概览）
- 页面：`health_mobile/src/main/resources/static/pages/health-record.html`、`health-recordDetail.html`
- 数据来源：复用 `POST /health_report/trend`（报告级趋势概览）

## 3. 接口分层（OOP 与工程结构）
- Dubbo Service 接口：`health_interface/src/main/java/com/healthboot/service/*.java`
- Provider 实现：`health_service_provider/src/main/java/com/healthboot/service/impl/*.java`
- MyBatis DAO + XML：`health_service_provider/src/main/java/com/healthboot/dao/*.java` 与 `health_service_provider/src/main/resources/com/healthboot/dao/*.xml`

## 4. AI 辅助排班（可选演示点）
- 后台接口：`POST /schedule/aiGenerate`
- 环境变量：`DEEPSEEK_API_KEY`
- 相关代码：`health_service_provider/src/main/java/com/healthboot/service/impl/AiSchedulingClient.java`

## 4.2 AI 健康问答/随访话术（演示）
- 页面：`health_mobile/src/main/resources/static/pages/ai_assistant.html`
- 接口：`POST /ai/chat`、`POST /ai/followup`
- 相关代码：`health_service_provider/src/main/java/com/healthboot/service/impl/AiAssistantServiceImpl.java`

## 4.3 管理师工作量统计（后台报表）
- 页面：`health_backend/src/main/resources/static/pages/report_manager.html`
- 接口：`GET /report/health/managerWorkload`

## 5. 完成度评估入口
详见：
- `docs/progress.md`
- `docs/progress/开题报告功能完成度评估.md`
