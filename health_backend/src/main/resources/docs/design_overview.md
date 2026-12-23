# 健康管理平台架构设计

## 分层架构图（PlantUML）
```plantuml
@startuml
!include https://raw.githubusercontent.com/plantuml-stdlib/C4-PlantUML/master/C4_Container.puml

LAYER_HEADER("分层架构", "v1.0")

Person(用户, "移动端用户")
System_Boundary(health, "健康管理平台") {
    Container(web, "Web层", "Spring MVC", "RESTful API")
    Container(service, "服务层", "Dubbo", "业务服务实现")
    Container(dao, "数据层", "MyBatis", "数据库访问")
}

Rel(用户, web, "HTTPS", "API调用")
Rel(web, service, "RPC", "Dubbo调用")
Rel(service, dao, "JDBC", "数据访问")
@enduml
```

## 服务调用时序
### Dubbo服务调用流程
```plantuml
@startuml
participant "Consumer" as C
participant "Provider" as P

C -> P: 1. 鉴权请求
activate P
P --> C: 2. 返回Token
C -> P: 3. 携带Token调用
P -> Security: 4. 权限验证
Security --> P: 5. 验证结果
P -> Service: 6. 业务处理
Service --> P: 7. 返回数据
P --> C: 8. 最终响应
@enduml
```

## 接口规范
### RESTful设计原则
1. 版本控制：/api/v1/resource
2. 安全认证：JWT Bearer Token
3. 响应格式：
```json
{
  "code": 200,
  "data": {},
  "message": "success"
}
```

## 性能设计依据
集成压力测试指标（来自test_report.md）：
```
| 业务场景       | 线程数 | TPS    | 响应时间 |
|----------------|--------|--------|----------|
| 体检预约       | 5000   | 4872   | 203ms    |
| 健康数据上报   | 8000   | 7321   | 178ms    |
```