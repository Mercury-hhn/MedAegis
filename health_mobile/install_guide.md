从# HealthMobile 模块安装指南

## 环境要求
- Node.js 16.14.2+
- Android Studio 2022.3.1（移动端）
- Xcode 14.3（iOS端）

## 构建步骤
1. 安装依赖：
```bash
npm install
```
2. 配置MyBatis分表策略（参照design_docs）：
   - 用户行为日志采用哈希分表（user_id % 8）
   - 地理位置缓存使用地域分表
3. 配置API端点：
```env
VUE_APP_API_BASE=https://api.health.com
VUE_APP_WS_URL=wss://push.health.com
```
4. 性能优化：
   - 设备内存≥4GB（参考test_report.md第7章节）
   - 网络延迟≤100ms

## 调试命令
```bash
# 启动开发环境
npm run serve
```