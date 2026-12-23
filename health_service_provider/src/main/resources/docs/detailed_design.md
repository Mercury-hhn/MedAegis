# 体检预约业务详细设计

## 业务类图（PlantUML）
```plantuml
@startuml
!include https://raw.githubusercontent.com/plantuml-stdlib/C4-PlantUML/master/C4_Component.puml

class 预约服务 {
  +创建预约()
  +取消预约()
  +查询可用时段()
}

class 支付服务 {
  +生成支付订单()
  +支付回调()
}

class 通知服务 {
  +发送短信提醒()
  +推送微信通知()
}

预约服务 "1" -- "1" 支付服务 : 使用
预约服务 "1" -- "1" 通知服务 : 使用
@enduml
```

## 预警推送接口规范
```json
{
  "接口名称": "预警信息实时推送",
  "协议类型": "WebSocket",
  "请求参数": {
    "userId": "用户ID",
    "deviceId": "监测设备ID"
  },
  "响应格式": {
    "alertType": "预警类型",
    "timestamp": "发生时间",
    "suggestion": "处置建议"
  },
  "性能指标": "参照test_report.md中89ms响应要求"
}
```

## MyBatis分表策略
| 策略类型 | 实施方式 | 适用场景 |
|----------|----------|----------|
| 时间分表 | 按月份分表（体检记录_202301） | 历史数据归档 |
| 哈希分表 | 用户ID取模分10表 | 高并发查询 |
| 地域分表 | 按行政区划代码分表 | 区域业务隔离 |

## 设计依据
1. 交互流程引用：[健康数据上报时序图](design_overview.md#健康数据上报时序)
2. 性能指标来源：[压力测试报告](test_report.md) 89ms预警响应数据
3. 原型规范遵循：[Figma设计稿](http://internal.design/health-mobile)