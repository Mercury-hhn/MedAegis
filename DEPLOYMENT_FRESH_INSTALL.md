# Health Boot 从零安装版

本文档给新机器使用，按推荐环境从零安装 JDK、Maven、MySQL、Redis、Zookeeper，并完成数据库导入、项目构建和启动。

## 1. 推荐环境

以下组合是本仓库当前推荐的开发和部署环境。

| 组件 | 推荐版本 | 示例安装目录 |
| --- | --- | --- |
| Windows | Windows 10 / 11 64 位 | `C:\Windows` |
| JDK | `17 LTS` | `D:\JavaLibrary\jdk-17.0.12` |
| Maven | `3.6.3` | `D:\JavaLibrary\apache-maven-3.6.3` |
| MySQL | `8.0.42` | `D:\JavawebTools\mysql-8.0.42-winx64` |
| Redis | `8.0.1 Windows x64` | `D:\JavawebTools\Redis-8.0.1-Windows-x64-msys2-with-Service` |
| Zookeeper | `3.9.3` | `D:\Tools\apache-zookeeper-3.9.3-bin` |
| Node.js | `18 LTS`，可选 | `D:\NodeJS\node-v18.x.x-win-x64` |

说明：
- 当前仓库也已在 `JDK 22` 环境下通过构建，但推荐你优先用 `JDK 17 LTS`，部署更稳。
- 如果你完全按本文档的目录安装，后面的命令可以直接照抄。

## 2. 先准备目录

建议先在磁盘上准备以下目录：

```text
D:\JavaLibrary
D:\JavawebTools
D:\Tools
D:\NodeJS
```

项目仓库目录示例：

```text
D:\biyesheji\yiliao\health_boot
```

## 3. 安装 JDK 17

### 3.1 下载和安装
下载 JDK 17 x64 安装包或压缩包，安装到：

```text
D:\JavaLibrary\jdk-17.0.12
```

### 3.2 配置环境变量
以管理员身份打开 PowerShell，执行：

```powershell
setx JAVA_HOME "D:\JavaLibrary\jdk-17.0.12" /M
setx PATH "%PATH%;%JAVA_HOME%\bin" /M
```

如果 `setx PATH` 因系统 PATH 过长失败，就手动在“系统环境变量”里追加：

```text
%JAVA_HOME%\bin
```

### 3.3 验证
重新打开一个新的 PowerShell 窗口，执行：

```powershell
java -version
javac -version
```

预期：
- 能看到 `17.x.x`
- 没有 `java not found`

## 4. 安装 Maven 3.6.3

### 4.1 解压
下载 Maven 二进制压缩包，解压到：

```text
D:\JavaLibrary\apache-maven-3.6.3
```

### 4.2 配置环境变量
执行：

```powershell
setx MAVEN_HOME "D:\JavaLibrary\apache-maven-3.6.3" /M
setx PATH "%PATH%;%MAVEN_HOME%\bin" /M
```

### 4.3 验证
重新打开 PowerShell，执行：

```powershell
mvn -version
```

预期：
- `Apache Maven 3.6.3`
- Java 版本显示为 `17`

说明：
- 你本机如果已经有 `C:\Users\59338\.m2\settings.xml` 的 `properties` 告警，这不是仓库问题，不影响构建。

## 5. 安装 MySQL 8.0.42

本文以压缩包版为例，最容易控制目录和服务。

### 5.1 解压目录
解压到：

```text
D:\JavawebTools\mysql-8.0.42-winx64
```

### 5.2 创建数据目录
手动创建：

```text
D:\JavawebTools\mysql-8.0.42-winx64\data
```

### 5.3 新建 `my.ini`
在 `D:\JavawebTools\mysql-8.0.42-winx64` 下创建 `my.ini`，内容建议如下：

```ini
[client]
port=3306
default-character-set=utf8mb4

[mysqld]
port=3306
basedir=D:/JavawebTools/mysql-8.0.42-winx64
datadir=D:/JavawebTools/mysql-8.0.42-winx64/data
max_connections=200
character-set-server=utf8mb4
collation-server=utf8mb4_general_ci
default_authentication_plugin=mysql_native_password
sql_mode=STRICT_TRANS_TABLES,NO_ENGINE_SUBSTITUTION
```

### 5.4 初始化数据库
进入 MySQL `bin` 目录：

```powershell
cd D:\JavawebTools\mysql-8.0.42-winx64\bin
```

执行初始化：

```powershell
.\mysqld.exe --initialize-insecure --console
```

说明：
- 这里用 `--initialize-insecure`，表示初始 `root` 没密码，后面再手动设置成 `root`
- 如果你已经初始化过一次，不要重复执行，否则会报数据目录非空

### 5.5 安装 Windows 服务
管理员 PowerShell 下执行：

```powershell
cd D:\JavawebTools\mysql-8.0.42-winx64\bin
.\mysqld.exe --install MySQL80 --defaults-file="D:\JavawebTools\mysql-8.0.42-winx64\my.ini"
net start MySQL80
```

### 5.6 设置 root 密码并创建数据库
执行：

```powershell
cd D:\JavawebTools\mysql-8.0.42-winx64\bin
.\mysql.exe -uroot
```

进入 MySQL 后执行：

```sql
ALTER USER 'root'@'localhost' IDENTIFIED BY 'root';
CREATE DATABASE IF NOT EXISTS health_test DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
FLUSH PRIVILEGES;
exit;
```

### 5.7 验证
执行：

```powershell
Test-NetConnection 127.0.0.1 -Port 3306
D:\JavawebTools\mysql-8.0.42-winx64\bin\mysql.exe -uroot -proot -e "SHOW DATABASES;"
```

预期：
- `TcpTestSucceeded : True`
- 数据库列表中能看到 `health_test`

## 6. 安装 Redis 8.0.1

### 6.1 解压目录
解压到：

```text
D:\JavawebTools\Redis-8.0.1-Windows-x64-msys2-with-Service
```

### 6.2 准备配置文件
建议复制一份配置文件为项目使用，例如：

```text
D:\JavawebTools\Redis-8.0.1-Windows-x64-msys2-with-Service\redis-health.conf
```

关键配置建议如下：

```conf
bind 127.0.0.1
port 6379
protected-mode yes
requirepass 123456
appendonly no
save ""
```

### 6.3 手动启动 Redis
执行：

```powershell
cd D:\JavawebTools\Redis-8.0.1-Windows-x64-msys2-with-Service
.\redis-server.exe .\redis-health.conf
```

如果你希望另开窗口常驻，可以在 Windows Terminal 新开一个标签页运行它。

### 6.4 验证
再开一个 PowerShell 执行：

```powershell
cd D:\JavawebTools\Redis-8.0.1-Windows-x64-msys2-with-Service
.\redis-cli.exe -a 123456 ping
```

预期：

```text
PONG
```

说明：
- 本项目默认 Redis 密码是 `123456`
- 如果你本机 `6379` 已经被其它 Redis 占用，仓库启动脚本会自动隔离到 `6380-6390`

## 7. 安装 Zookeeper 3.9.3

### 7.1 解压目录
解压到：

```text
D:\Tools\apache-zookeeper-3.9.3-bin
```

### 7.2 创建数据目录
手动创建：

```text
D:\Tools\apache-zookeeper-3.9.3-bin\data
```

### 7.3 配置 `zoo.cfg`
进入：

```text
D:\Tools\apache-zookeeper-3.9.3-bin\conf
```

复制：

```text
zoo_sample.cfg -> zoo.cfg
```

把 `zoo.cfg` 改成：

```conf
tickTime=2000
initLimit=10
syncLimit=5
dataDir=D:/Tools/apache-zookeeper-3.9.3-bin/data
clientPort=2181
admin.serverPort=8081
```

### 7.4 启动 Zookeeper
执行：

```powershell
cd D:\Tools\apache-zookeeper-3.9.3-bin\bin
$env:SERVER_JVMFLAGS='-Dzookeeper.extendedTypesEnabled=true'
.\zkServer.cmd start
```

### 7.5 验证
执行：

```powershell
Test-NetConnection 127.0.0.1 -Port 2181
```

预期：
- `TcpTestSucceeded : True`

说明：
- 后台 Jetty Admin 端口一般会是 `8081`
- 看到 `Connection reset`、`Expiring session` 这类日志通常只是客户端断开，不代表 Zookeeper 启动失败

## 8. 可选安装 Node.js 18

只有在你需要 Playwright 浏览器验收时才需要安装。

### 8.1 安装目录
建议安装到：

```text
D:\NodeJS\node-v18.x.x-win-x64
```

### 8.2 配置 PATH
执行：

```powershell
setx PATH "%PATH%;D:\NodeJS\node-v18.x.x-win-x64" /M
```

### 8.3 验证
执行：

```powershell
node -v
npm -v
```

## 9. 获取项目源码

项目目录示例：

```text
D:\biyesheji\yiliao\health_boot
```

进入根目录：

```powershell
cd D:\biyesheji\yiliao\health_boot
```

## 10. 导入数据库

### 10.1 导入基础库
执行：

```powershell
D:\JavawebTools\mysql-8.0.42-winx64\bin\mysql.exe -uroot -proot health_test < .\db\health_test.sql
```

### 10.2 执行清洗增强脚本
执行：

```powershell
D:\JavawebTools\mysql-8.0.42-winx64\bin\mysql.exe -uroot -proot health_test < .\db\health_test_cleanup_enriched_20260315.sql
```

### 10.3 数据库文件位置
- 基础脚本：[health_test.sql](/D:/biyesheji/yiliao/health_boot/db/health_test.sql)
- 清洗增强脚本：[health_test_cleanup_enriched_20260315.sql](/D:/biyesheji/yiliao/health_boot/db/health_test_cleanup_enriched_20260315.sql)
- 数据库说明：[db/README.md](/D:/biyesheji/yiliao/health_boot/db/README.md)

## 11. 项目关键配置

按推荐环境执行时，通常不需要改源码配置，但你需要知道系统默认依赖的是这些值。

### 11.1 provider
- 端口：`81`
- MySQL：`127.0.0.1:3306/health_test`
- Redis：默认 `127.0.0.1:6379`，密码 `123456`
- Zookeeper：`127.0.0.1:2181`

配置文件：
- [application.properties](/D:/biyesheji/yiliao/health_boot/health_service_provider/src/main/resources/application.properties)

### 11.2 backend
- 端口：`82`
- Redis：默认 `127.0.0.1:6379`
- Zookeeper：`127.0.0.1:2181`

配置文件：
- [application.properties](/D:/biyesheji/yiliao/health_boot/health_backend/src/main/resources/application.properties)

### 11.3 mobile
- 端口：`84`
- Redis：默认 `127.0.0.1:6379`
- Zookeeper：`127.0.0.1:2181`

配置文件：
- [application.properties](/D:/biyesheji/yiliao/health_boot/health_mobile/src/main/resources/application.properties)

## 12. 构建项目

在仓库根目录执行：

```powershell
mvn -DskipTests clean package
```

构建成功后，关键产物是：
- `health_service_provider\target\health_service_provider-1.0-SNAPSHOT.jar`
- `health_backend\target\health_backend-1.0-SNAPSHOT.jar`
- `health_mobile\target\health_mobile-1.0-SNAPSHOT.jar`

如果你只是改了静态页面，也建议至少重新执行一次 `package`，因为当前启动方式是跑 `target` 下的 jar。

## 13. 启动项目

### 13.1 推荐：使用一键启动脚本
执行：

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\start_health_boot.ps1
```

或者：

```bat
scripts\start_health_boot.bat
```

### 13.2 启动脚本会做什么
- 检查 `java` 和 `mvn`
- 检查 `MySQL 3306`
- 检查 `Zookeeper 2181`
- 检查 `Redis 6379`
- 如果 `6379` 不可用或密码不匹配，自动隔离 Redis 到 `6380-6390`
- 启动 `provider / backend / mobile`
- 输出实际使用的 Redis 端口
- 输出后台和移动端访问地址

### 13.3 停止项目
执行：

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\stop_health_boot.ps1
```

或者：

```bat
scripts\stop_health_boot.bat
```

说明：
- 停止脚本只停 `81 / 82 / 84`
- 不会停你的 MySQL、Redis、Zookeeper

## 14. 启动后验证

### 14.1 验证端口
执行：

```powershell
netstat -ano | findstr ":81"
netstat -ano | findstr ":82"
netstat -ano | findstr ":84"
```

如果看到 `LISTENING`，说明服务已经起来。

### 14.2 验证页面入口
- 后台管理端：[http://127.0.0.1:82/login.html](http://127.0.0.1:82/login.html)
- 移动端登录页：[http://127.0.0.1:84/pages/login.html](http://127.0.0.1:84/pages/login.html)
- 移动端兼容入口：[http://127.0.0.1:84/login](http://127.0.0.1:84/login)

### 14.3 测试账号
- 后台：`admin / 123456`
- 移动端：`demo_member@health.test / 123456`

账号说明同步维护在：
- [README.md](/D:/biyesheji/yiliao/health_boot/README.md)

## 15. 浏览器联调建议

### 后台优先检查
- 登录
- 主工作台
- 会员管理
- 预约管理
- 机构管理
- 报表分析
- 报告审核
- 随访工作台

### 移动端优先检查
- 登录
- 首页
- 套餐预约
- 报告列表
- 个人中心
- 预约记录

## 16. Playwright 自动验收

如果你需要跑浏览器自动化验收，再执行：

```powershell
npm install
npx playwright install chromium
npm run pw:test
```

## 17. 常见问题

### 1. `java` 或 `mvn` 命令找不到
说明环境变量没生效。关闭当前终端，重新打开新的 PowerShell 再试。

### 2. MySQL 能启动，但项目连不上数据库
先检查：
- 用户名是否是 `root`
- 密码是否是 `root`
- 数据库是否已经创建 `health_test`
- `3306` 是否被其它服务占用

### 3. Redis 启动了，但脚本仍提示密码不匹配
先手动验证：

```powershell
D:\JavawebTools\Redis-8.0.1-Windows-x64-msys2-with-Service\redis-cli.exe -a 123456 ping
```

如果没有返回 `PONG`，说明 Redis 配置不是项目默认值。

### 4. 访问 `84/login` 出现英文默认登录页
当前仓库已经修复为自动跳转到自定义登录页。如果你仍看到英文页，先执行 `Ctrl+F5` 强刷。

### 5. 页面改了但浏览器没变化
说明你只改了源码，没有重新打包。执行：

```powershell
mvn -DskipTests package
powershell -ExecutionPolicy Bypass -File .\scripts\start_health_boot.ps1 -SkipBuild
```

### 6. Zookeeper 日志里有 `Connection reset`
这通常是客户端连接断开，不是注册中心启动失败。只要 `2181` 端口通、provider/backend/mobile 能注册，就可以继续。

## 18. 最小发布包

仓库已经支持生成最小运行包，只包含关键运行文件：
- 3 个运行 jar
- 启停脚本
- 数据库脚本
- 根 `README.md`
- 根 `DEPLOYMENT.md`

不包含：
- `docs`
- `test-results`
- Playwright 测试产物
- 其它开发期辅助文件

生成命令：

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\package_release.ps1 -OutputName health_boot_release_20260316
```
