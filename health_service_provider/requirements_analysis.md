# 健康服务提供方需求分析

## Dubbo服务接口规范
1. 接口版本控制：
   - 使用`<dubbo:service version="1.0.0">`明确版本号
   - 参考test_report.md 7.3章节接口兼容性要求

2. 超时配置：
```properties
# 服务超时配置（单位：毫秒）
dubbo.provider.timeout=3000
```

## 性能指标要求
- 服务调用TP99 ≤500ms（引用test_report.md 7.1章节压测数据）
- 服务注册发现延迟 ≤100ms

## 技术选型
- Dubbo 3.0.12（与pom.xml保持版本一致）
- Nacos 2.2.3 注册中心
- Sentinel 1.8.6 流量控制