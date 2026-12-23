# 演示基线说明

## 目标

为 `health_test` 提供一份可以直接回灌的完整演示数据库基线，避免每次都依赖手工执行多份 SQL 和临时补数。

## 基线文件

- 最新基线：
  [health_test_demo_baseline_latest.sql](/D:/biyesheji/yiliao/health_boot/db/baselines/health_test_demo_baseline_latest.sql)
- 历史归档目录：
  [archive](/D:/biyesheji/yiliao/health_boot/db/baselines/archive)

## 导出

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\export_health_test_baseline.ps1
```

默认行为：

- 导出当前 `health_test` 为最新基线
- 同时复制一份时间戳归档

可选参数：

- 指定输出路径：

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\export_health_test_baseline.ps1 `
  -OutputPath .\db\baselines\health_test_demo_baseline_latest.sql
```

- 只更新 latest，不保留 archive：

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\export_health_test_baseline.ps1 -NoArchive
```

## 恢复

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\restore_health_test_demo.ps1
```

默认行为：

- 使用 `db/baselines/health_test_demo_baseline_latest.sql`
- 重建并导入 `health_test`
- 自动校验：
  - 后台账号 `admin`
  - 移动端演示账号 `demo_member@health.test`
  - 带 `appointmentCode` 的预约样本
  - 演示报告样本
  - 紧急咨询样本

自定义恢复文件：

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\restore_health_test_demo.ps1 `
  -DumpPath .\db\baselines\archive\health_test_demo_baseline_YYYYMMDD_HHMMSS.sql
```

## 推荐完整流程

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\restore_health_test_demo.ps1
powershell -ExecutionPolicy Bypass -File .\scripts\start_health_boot.ps1 -SkipBuild -NoWatchVerifyCode
powershell -ExecutionPolicy Bypass -File .\scripts\smoke_realistic_demo.ps1
```

## 不推荐路径

不建议把 `start_health_boot.ps1 -Rebuild` 当作完整演示库恢复入口。它更偏向基础库重建，会重放基础 SQL 和迁移，而不是直接恢复“当前这份完整演示状态”。
