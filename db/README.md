# 数据库说明

当前项目的演示库已经从“基础建表 + 零散补数”切换为“基础库 + 增量迁移 + 全量演示基线”三层结构。

## 文件结构

- 基础建表与原始种子：
  [health_test.sql](/D:/biyesheji/yiliao/health_boot/db/health_test.sql)
- 2026-03-15 清洗与增强脚本：
  [health_test_cleanup_enriched_20260315.sql](/D:/biyesheji/yiliao/health_boot/db/health_test_cleanup_enriched_20260315.sql)
- 增量迁移目录：
  [migrations](/D:/biyesheji/yiliao/health_boot/db/migrations)
- 当前可回灌演示基线目录：
  [baselines](/D:/biyesheji/yiliao/health_boot/db/baselines)
- 基线/恢复使用说明：
  [DEMO_BASELINE.md](/D:/biyesheji/yiliao/health_boot/db/DEMO_BASELINE.md)

## 推荐用法

### 1. 新环境恢复完整演示库

优先使用完整基线恢复，不要再依赖旧的“基础 SQL + 手工补数”方式。

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\restore_health_test_demo.ps1
powershell -ExecutionPolicy Bypass -File .\scripts\start_health_boot.ps1 -SkipBuild -NoWatchVerifyCode
```

### 2. 导出当前演示库基线

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\export_health_test_baseline.ps1
```

默认会生成：

- 最新基线：
  [health_test_demo_baseline_latest.sql](/D:/biyesheji/yiliao/health_boot/db/baselines/health_test_demo_baseline_latest.sql)
- 历史归档目录：
  [archive](/D:/biyesheji/yiliao/health_boot/db/baselines/archive)

### 3. 验证恢复后的业务链路

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\smoke_realistic_demo.ps1
```

## 当前演示数据覆盖

这套演示数据已经覆盖以下业务模块：

- 会员主档、人群分类、机构样本会员
- 家属管理、家属历史报告
- 套餐收藏、推荐套餐
- 健康报告列表、趋势、指标项、版本、PDF、分享、访问日志
- 报告解读、追问回复
- 预约成功、改期、取消、审核待处理、审核拒绝
- 会员消息、消息模板、发送日志、失败重试样本
- AI 提示词、敏感词、调用日志
- 健康咨询、紧急咨询、已读未读混合消息
- 随访任务、随访记录
- 干预计划、历史版本、关闭样本、反馈样本
- 科室、医生、排班

## 注意事项

- 需要完整演示库时，不建议直接使用 `start_health_boot.ps1 -Rebuild`。该路径会重放基础脚本和全部迁移，更适合结构重建，不适合作为“当前演示基线恢复”入口。
- 当前项目里存在历史迁移和演示补数迁移的叠加，完整可用状态以基线导出文件为准。
- 如需查看每个账号对应的数据和场景，请看：
  [realistic_demo_data_map.md](/D:/biyesheji/yiliao/health_boot/docs/testing/realistic_demo_data_map.md)
