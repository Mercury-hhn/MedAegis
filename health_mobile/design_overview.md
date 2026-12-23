# HealthMobile 模块设计概览

## 接口降级策略
1. 核心接口（用户登录/健康数据同步）：
   - 超时阈值：3000ms（参考test_report.md第7章节TP99指标）
   - 失败率≥30%时切换本地缓存模式

2. 非核心接口（运动轨迹/社交功能）：
   - 超时阈值：5000ms
   - 失败率≥50%时返回精简数据结构

3. 降级开关配置：
```properties
# 开启自动降级（0-关闭 1-开启）
circuit.breaker.enable=1
# 最大并发请求数
system.max.concurrent=200
```

## 性能验证指标
- API响应TP99 ≤800ms（对应test_report.md 7.2章节）
- 心跳包成功率≥99.9%（对应test_report.md 7.4章节）