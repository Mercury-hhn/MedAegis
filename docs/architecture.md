# 项目架构（Health Boot）

Health Boot 是一个 Dubbo 多模块工程，采用“接口定义（interface）/ 服务提供（provider）/ 多端消费（backend、mobile）”的分层方式组织代码。

## 1. 模块与职责

| 模块 | 职责 | 典型内容 |
|---|---|---|
| `health_common` | 公共实体、DTO、工具类、常量 | `pojo/`、`dto/`、`utils/` |
| `health_interface` | Dubbo 服务接口定义 | `com.healthboot.service.*` |
| `health_service_provider` | Dubbo 服务实现 + MyBatis DAO + 业务规则 | `service/impl/`、`dao/`、`resources/com/healthboot/dao/*.xml` |
| `health_backend` | 后台管理端（REST + 静态管理页） | `controller/`、`static/pages/` |
| `health_mobile` | 移动端 H5（REST + 静态页面） | `controller/`、`static/pages/` |

入口类：
- `health_service_provider`: `com.healthboot.ProviderApplication`
- `health_backend`: `com.healthboot.BackendApplication`
- `health_mobile`: `com.healthboot.MobileApplication`

## 2. 依赖组件与运行拓扑

```mermaid
flowchart LR
  subgraph Consumer
    Backend[health_backend\nSpring Boot\n:82]
    Mobile[health_mobile\nSpring Boot\n:84]
  end

  subgraph Provider
    Service[health_service_provider\nSpring Boot + Dubbo\n:81]
  end

  ZK[(Zookeeper\n:2181)]
  Redis[(Redis\n:6379)]
  MySQL[(MySQL\n:3306 / health_test)]

  Backend --- ZK
  Mobile --- ZK
  Service --- ZK

  Backend -->|Dubbo RPC| Service
  Mobile -->|Dubbo RPC| Service

  Service --> MySQL
  Service --> Redis
  Backend --> Redis
  Mobile --> Redis
```

说明：
- Dubbo 使用 Zookeeper 作为注册中心（各模块 `application.properties` 可见 `dubbo.registry.address`）。
- 业务数据主要落库 MySQL；热点/会话/缓存使用 Redis。

## 3. 典型调用链（移动端预约示例）

1. 用户访问 `health_mobile` 静态页（H5）。
2. H5 调用 `health_mobile` 的 REST Controller。
3. `health_mobile` 作为 Dubbo Consumer 调用 `health_service_provider` 的 Dubbo Service。
4. `health_service_provider` 执行业务逻辑，访问 MyBatis DAO（XML 映射）并读写 MySQL / Redis。
5. 返回结果到 `health_mobile`，最终渲染在页面。

## 4. 配置约定（与代码一致）
- 统一使用 `application.properties`。
- 大部分外部依赖支持环境变量覆盖（例如 Redis、DB、ZK 连接串）。
- 数据库初始化脚本：`db/health_test.sql`。

