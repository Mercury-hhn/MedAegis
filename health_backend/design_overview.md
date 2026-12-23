# HealthBackend 模块设计概览

## Dubbo服务调用参数规范
1. 服务版本号规范：
```properties
dubbo.reference.version=2.0.0
dubbo.provider.version=2.0.0
```
2. 超时配置（参考test_report.md第7章节性能指标）：
```properties
dubbo.consumer.timeout=3000
```
3. 重试机制（异常时自动重试2次）
4. 负载均衡策略：
```properties
dubbo.loadbalance=leastactive
```

## 服务降级策略
- 故障率≥50%时自动熔断
- 慢调用比例≥40%触发限流