# Health Boot 部署说明

部署文档现在拆成两个版本，按你的场景直接选一种：

## 1. 从零安装版
适用场景：
- 新机器第一次搭环境
- 还没安装 JDK / Maven / MySQL / Redis / Zookeeper
- 需要一步一步完成环境安装、数据库导入和项目启动

文档：
- [DEPLOYMENT_FRESH_INSTALL.md](/D:/biyesheji/yiliao/health_boot/DEPLOYMENT_FRESH_INSTALL.md)

## 2. 已有环境快速检查版
适用场景：
- 机器上已经有 Java、Maven、MySQL、Redis、Zookeeper
- 只需要核对当前环境是否符合项目要求
- 需要快速定位“为什么启动不起来”这类问题

文档：
- [DEPLOYMENT_QUICK_CHECK.md](/D:/biyesheji/yiliao/health_boot/DEPLOYMENT_QUICK_CHECK.md)

## 3. 推荐使用方式
- 如果你现在是新电脑、新系统，直接看“从零安装版”
- 如果你只是换了一台已有开发环境的机器，或者环境已经装过，直接看“已有环境快速检查版”

## 4. 当前推荐环境
- JDK：`17 LTS`
- Maven：`3.6.3`
- MySQL：`8.0.42`
- Redis：`8.0.1 Windows x64`
- Zookeeper：`3.9.3`
- Node.js：`18 LTS`，仅在需要 Playwright 验收时安装

## 5. 测试账号
- 后台：`admin / 123456`
- 移动端：`demo_member@health.test / 123456`

## 6. 系统入口
- 后台管理端：[http://127.0.0.1:82/login.html](http://127.0.0.1:82/login.html)
- 移动端登录页：[http://127.0.0.1:84/pages/login.html](http://127.0.0.1:84/pages/login.html)
- 移动端兼容入口：[http://127.0.0.1:84/login](http://127.0.0.1:84/login)

## 7. 数据库脚本
- 基础脚本：[health_test.sql](/D:/biyesheji/yiliao/health_boot/db/health_test.sql)
- 清洗增强脚本：[health_test_cleanup_enriched_20260315.sql](/D:/biyesheji/yiliao/health_boot/db/health_test_cleanup_enriched_20260315.sql)
- 数据库说明：[db/README.md](/D:/biyesheji/yiliao/health_boot/db/README.md)
