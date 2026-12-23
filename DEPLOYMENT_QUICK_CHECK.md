# Health Boot 已有环境快速检查版

本文档给已经装过开发环境的机器使用。目标不是教你从零安装，而是用最短路径确认当前环境是否符合项目要求，并快速定位启动失败原因。

## 1. 使用前提

适合以下场景：
- Java、Maven、MySQL、Redis、Zookeeper 已经装过
- 你只想确认“这台机器能不能直接跑 health_boot”
- 项目启动失败，需要快速排查差异

如果你还没有安装这些环境，直接看：
- [DEPLOYMENT_FRESH_INSTALL.md](/D:/biyesheji/yiliao/health_boot/DEPLOYMENT_FRESH_INSTALL.md)

## 2. 目标环境基线

当前项目推荐基线：
- JDK：`17 LTS`
- Maven：`3.6.3`
- MySQL：`8.0.42`
- Redis：`8.0.1 Windows x64`
- Zookeeper：`3.9.3`

项目运行关键端口：
- MySQL：`3306`
- Zookeeper：`2181`
- Redis：`6379`，如果冲突可被脚本自动隔离到 `6380-6390`
- provider：`81`
- backend：`82`
- mobile：`84`

## 3. 五分钟快速核对

在项目根目录打开 PowerShell：

```powershell
cd D:\biyesheji\yiliao\health_boot
```

按顺序执行下面检查。

### 3.1 检查 Java

```powershell
java -version
javac -version
```

通过标准：
- 命令存在
- 推荐看到 `17.x.x`

如果失败：
- 检查 `JAVA_HOME`
- 检查 `PATH` 是否包含 `%JAVA_HOME%\bin`

### 3.2 检查 Maven

```powershell
mvn -version
```

通过标准：
- 命令存在
- 推荐看到 `Apache Maven 3.6.3`
- Java 指向你想用的 JDK

说明：
- 如果看到 `C:\Users\59338\.m2\settings.xml` 的 `properties` 告警，可以先忽略，只要 Maven 还能正常运行即可

### 3.3 检查 MySQL

```powershell
Test-NetConnection 127.0.0.1 -Port 3306
```

通过标准：
- `TcpTestSucceeded : True`

继续检查数据库和账号：

```powershell
mysql -uroot -proot -e "SHOW DATABASES;"
```

通过标准：
- 能连接
- 能看到 `health_test`

如果失败：
- 确认 MySQL 服务已启动
- 确认密码是 `root`
- 确认库名是 `health_test`

### 3.4 检查 Redis

```powershell
Test-NetConnection 127.0.0.1 -Port 6379
```

如果 `6379` 通，再验证密码：

```powershell
redis-cli -a 123456 ping
```

通过标准：
- 返回 `PONG`

如果失败：
- 说明 `6379` 上的 Redis 不是项目默认配置
- 这种情况不一定要手工修，启动脚本会自动隔离到 `6380-6390`

### 3.5 检查 Zookeeper

```powershell
Test-NetConnection 127.0.0.1 -Port 2181
```

通过标准：
- `TcpTestSucceeded : True`

如果失败：
- 先确认 Zookeeper 服务是否已启动
- 再检查 `zoo.cfg` 的 `clientPort=2181`

## 4. 检查项目配置是否匹配当前机器

当前项目默认配置文件：
- provider：[application.properties](/D:/biyesheji/yiliao/health_boot/health_service_provider/src/main/resources/application.properties)
- backend：[application.properties](/D:/biyesheji/yiliao/health_boot/health_backend/src/main/resources/application.properties)
- mobile：[application.properties](/D:/biyesheji/yiliao/health_boot/health_mobile/src/main/resources/application.properties)

重点只核对这几项：
- MySQL 是否还是 `127.0.0.1:3306/health_test`
- 用户名是否还是 `root`
- 密码是否还是 `root`
- Zookeeper 是否还是 `127.0.0.1:2181`
- Redis 是否允许脚本注入 `HEALTH_REDIS_HOST/PORT/PASSWORD`

如果你改过数据库账号密码，最容易出问题的是 provider 连库失败。

## 5. 检查数据库脚本是否已执行

数据库脚本位置：
- [health_test.sql](/D:/biyesheji/yiliao/health_boot/db/health_test.sql)
- [health_test_cleanup_enriched_20260315.sql](/D:/biyesheji/yiliao/health_boot/db/health_test_cleanup_enriched_20260315.sql)

快速确认测试账号是否已存在：

```powershell
mysql -uroot -proot -D health_test -e "SELECT id,name,email FROM t_member WHERE id=82;"
```

通过标准：
- 看到 `id=82`
- `email=demo_member@health.test`

再确认后台管理员：

```powershell
mysql -uroot -proot -D health_test -e "SELECT id,username FROM t_user WHERE username='admin';"
```

## 6. 检查构建产物是否存在

执行：

```powershell
Test-Path .\health_service_provider\target\health_service_provider-1.0-SNAPSHOT.jar
Test-Path .\health_backend\target\health_backend-1.0-SNAPSHOT.jar
Test-Path .\health_mobile\target\health_mobile-1.0-SNAPSHOT.jar
```

如果有 `False`，执行：

```powershell
mvn -DskipTests clean package
```

## 7. 快速启动

推荐直接用脚本：

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\start_health_boot.ps1
```

或者：

```bat
scripts\start_health_boot.bat
```

脚本会自动：
- 检查 Java、Maven、MySQL、Zookeeper
- 检查 Redis
- 如果 `6379` 不可用或密码不匹配，自动切换隔离 Redis
- 启动 `provider / backend / mobile`

## 8. 启动后立即验证

### 8.1 检查端口

```powershell
netstat -ano | findstr ":81"
netstat -ano | findstr ":82"
netstat -ano | findstr ":84"
```

通过标准：
- 三个端口都能看到 `LISTENING`

### 8.2 检查登录页
- 后台：[http://127.0.0.1:82/login.html](http://127.0.0.1:82/login.html)
- 移动端：[http://127.0.0.1:84/pages/login.html](http://127.0.0.1:84/pages/login.html)

### 8.3 测试账号
- 后台：`admin / 123456`
- 移动端：`demo_member@health.test / 123456`

## 9. 启动失败时按这个顺序排障

### 9.1 先看基础依赖
先确认下面三个是不是都通：

```powershell
Test-NetConnection 127.0.0.1 -Port 3306
Test-NetConnection 127.0.0.1 -Port 2181
Test-NetConnection 127.0.0.1 -Port 6379
```

### 9.2 再看运行日志

启动脚本日志目录：

```text
%TEMP%\health_boot_runtime
```

重点看：
- `provider.start.out.log`
- `provider.start.err.log`
- `backend.start.out.log`
- `backend.start.err.log`
- `mobile.start.out.log`
- `mobile.start.err.log`

### 9.3 常见故障判断

#### 情况 1：81 没起来
优先怀疑：
- provider jar 没打出来
- MySQL 连接失败
- Zookeeper 没起来

#### 情况 2：81 起了，82/84 起不来
优先怀疑：
- Dubbo 连不上 Zookeeper
- Redis 密码不匹配
- 端口被占用

#### 情况 3：登录页能打开，但登录失败
优先怀疑：
- 数据库里测试账号没导入
- 你用的不是文档里的账号
- 浏览器缓存还停留在旧页面

#### 情况 4：页面改了但没生效
执行：

```powershell
mvn -DskipTests package
powershell -ExecutionPolicy Bypass -File .\scripts\start_health_boot.ps1 -SkipBuild
```

然后浏览器 `Ctrl+F5`

## 10. 一键停止

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\stop_health_boot.ps1
```

或者：

```bat
scripts\stop_health_boot.bat
```

说明：
- 只会停 `81 / 82 / 84`
- 不会停 MySQL、Redis、Zookeeper

## 11. 你什么时候该回到“从零安装版”

如果出现下面任意情况，就别再做快速检查，直接回到完整安装文档：
- `java` 命令都不存在
- `mvn` 命令都不存在
- MySQL、Redis、Zookeeper 都还没装
- 你不确定当前机器到底装了什么版本

完整安装文档：
- [DEPLOYMENT_FRESH_INSTALL.md](/D:/biyesheji/yiliao/health_boot/DEPLOYMENT_FRESH_INSTALL.md)
