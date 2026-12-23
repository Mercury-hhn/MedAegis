# HealthBackend 模块安装指南

## 环境要求
- JDK 11+
- Maven 3.8.6+
- MySQL 8.0.28+

## 部署步骤
1. 配置数据库：
```sql
CREATE DATABASE health_db CHARACTER SET utf8mb4;
```
2. 导入MyBatis分表策略（参照design_docs）：
   - 时间分表：每月自动创建体检记录分表
   - 哈希分表：用户ID取模分10表
3. 配置Dubbo注册中心：
```properties
nacos.address=192.168.1.100:8848
dubbo.protocol.port=20880
```
4. 构建项目：
```bash
mvn clean package -DskipTests
```
5. 性能要求：
   - 服务器配置参考test_report.md第15章节
   - 预警响应时间≤89ms

## 运维命令
```bash
# 启动服务
java -jar health-backend.jar --spring.profiles.active=prod