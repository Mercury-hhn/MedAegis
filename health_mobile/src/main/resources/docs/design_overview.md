# 移动端架构设计

## 界面原型图（PlantUML）
```plantuml
@startuml
!include https://raw.githubusercontent.com/plantuml-stdlib/C4-PlantUML/master/C4_Component.puml

LAYER_HEADER("移动端界面架构", "v1.0")

Container_Boundary(移动端, "健康管理APP") {
    Component(登录页, "登录模块", "OAuth2.0认证")
    Component(首页, "健康看板", "数据可视化")
    Component(上报页, "数据上报", "多模态输入")
    Component(消息中心, "预警通知", "推送服务")
}

Rel(登录页, 首页, "跳转", "JWT Token")
Rel(首页, 上报页, "导航", "路由参数")
Rel(消息中心, 首页, "红点提醒", "事件总线")
@enduml
```

## 组件交互流程
### 健康数据上报时序
```plantuml
@startuml
participant Mobile
participant Gateway
participant Backend
participant MQ

Mobile -> Gateway: 1. 提交健康数据
Gateway -> Backend: 2. 鉴权请求
Backend --> Gateway: 3. 签名验证
Gateway -> MQ: 4. 异步写入队列
MQ -> Backend: 5. 消费处理
Backend --> Mobile: 6. 处理结果推送
@enduml
```

## 性能设计依据
集成压力测试指标（来自test_report.md）：
```
| 业务场景       | 线程数 | TPS    | 响应时间 |
|----------------|--------|--------|----------|
| 健康数据上报   | 8000   | 7321   | 178ms    |
| 预警信息推送   | 3000   | 2985   | 89ms     |
```

## 原型图规范
1. 使用Figma设计稿链接：http://internal.design/health-mobile
2. 交互规范：Material Design 3
3. 响应式布局：适配320px-768px屏幕