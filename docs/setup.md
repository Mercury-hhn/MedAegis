# 本地运行与部署（Health Boot）

## 1. 环境要求
- JDK 8+（推荐 JDK 17；编译目标为 1.8）
- Maven 3.6+
- MySQL 5.7+（脚本基线为 `health_test`）
- Redis（默认 `127.0.0.1:6379`）
- Zookeeper（默认 `127.0.0.1:2181`）

端口默认值：
- `health_service_provider`: `81`
- `health_backend`: `82`
- `health_mobile`: `84`

## 2. 初始化数据库
1. 创建数据库 `health_test`
2. 导入脚本 `db/health_test.sql`
3. （可选）执行 `db/migrations/*.sql` 启用增强能力（指标明细/随访任务/报告审核留痕等，详见 `docs/database.md`）

示例：
```bash
mysql -uroot -proot -e "CREATE DATABASE IF NOT EXISTS health_test DEFAULT CHARSET utf8mb4;"
mysql -uroot -proot health_test < db/health_test.sql
```

## 3. 启动外部依赖
- 启动 Redis
- 启动 Zookeeper

## 4. 构建
在项目根目录：
```bash
mvn -DskipTests clean install
```

> 说明：本仓库已显式设置 Maven 资源过滤编码为 UTF-8（避免 Windows/GBK 下 `MalformedInputException`）。

## 5. 启动顺序
建议按以下顺序启动：
1. `health_service_provider`
2. `health_backend`
3. `health_mobile`

示例：
```bash
cd health_service_provider && mvn spring-boot:run
cd ..\\health_backend && mvn spring-boot:run
cd ..\\health_mobile && mvn spring-boot:run
```

## 6. 验收入口
- 后台：`http://localhost:82/login.html`
- 移动端：`http://localhost:84/pages/index.html`

## 7. 快速自检

在项目根目录：

```bat
scripts\check_all.bat
```

或（跨平台）：

```bash
python scripts/verify_progress_md.py && python scripts/security_scan.py && mvn test -DskipTests
```

## 8. 常用环境变量
- DB（`health_service_provider`）：
  - `HEALTH_DB_URL`（例：`jdbc:mysql://127.0.0.1:3306/health_test?characterEncoding=UTF-8`）
  - `HEALTH_DB_USERNAME` / `HEALTH_DB_PASSWORD`
- Redis：
  - `HEALTH_REDIS_HOST` / `HEALTH_REDIS_PORT` / `HEALTH_REDIS_PASSWORD`
- Zookeeper：
  - `HEALTH_ZK_ADDRESS`（例：`zookeeper://127.0.0.1:2181`）
- 可选：AI 辅助排班
  - `DEEPSEEK_API_KEY`
- 可选：邮件通知（A9 发送日志/失败重发）
  - `HEALTH_MAIL_HOST`（例：`smtp.qq.com`）
  - `HEALTH_MAIL_PORT`（例：`587`）
  - `HEALTH_MAIL_USERNAME`（发件邮箱）
  - `HEALTH_MAIL_PASSWORD`（授权码/SMTP 密码）
  - `HEALTH_MAIL_FROMNAME`（例：`健康管理系统`）
  - `HEALTH_MAIL_SSL_PROTOCOLS`（默认 `TLSv1.2`）
  - （可选）定时重试开关：`HEALTH_NOTIFICATION_RETRY_ENABLED=true`
  - （可选）短信定时重试开关：`HEALTH_NOTIFICATION_RETRY_SMS_ENABLED=true`
  - （可选）重试参数：`HEALTH_NOTIFICATION_RETRY_MAX`（默认 3）、`HEALTH_NOTIFICATION_RETRY_MINUTES`（默认 10）、`HEALTH_NOTIFICATION_RETRY_BATCH`（默认 20）

- 可选：短信（阿里云短信，用于手机号验证码/短信通知）
  - `HEALTH_ALIYUN_ACCESS_KEY_ID`
  - `HEALTH_ALIYUN_ACCESS_KEY_SECRET`
  - `HEALTH_ALIYUN_SMS_SIGN_NAME`（默认：`健康管理系统`）
  - `HEALTH_ALIYUN_SMS_REGION`（默认：`cn-hangzhou`）

- 可选：七牛云（文件上传/图片存储）
  - `HEALTH_QINIU_ACCESS_KEY`
  - `HEALTH_QINIU_SECRET_KEY`
  - `HEALTH_QINIU_BUCKET`
