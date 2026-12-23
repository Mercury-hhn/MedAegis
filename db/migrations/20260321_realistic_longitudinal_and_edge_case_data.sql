-- Health Boot migration
-- Date: 2026-03-21
-- Purpose: 补齐真实联调所需的时间序列样本、异常场景样本和可登录测试账号

SET NAMES utf8mb4;

SET @demo_member_id := 82;
SET @demo_member_name := (SELECT name FROM t_member WHERE id = @demo_member_id LIMIT 1);
SET @demo_member_phone := (SELECT phoneNumber FROM t_member WHERE id = @demo_member_id LIMIT 1);
SET @demo_patient_id_card := COALESCE(
    (SELECT patientIdCard
     FROM t_order
     WHERE member_id = @demo_member_id
       AND patientIdCard IS NOT NULL
     ORDER BY id DESC
     LIMIT 1),
    '123456789000999999'
);
SET @demo_setmeal_id := COALESCE(
    (SELECT id FROM t_setmeal WHERE id = 12 LIMIT 1),
    (SELECT MIN(id) FROM t_setmeal)
);
SET @demo_address_id := COALESCE(
    (SELECT id FROM t_address WHERE id = 12 LIMIT 1),
    (SELECT MIN(id) FROM t_address)
);
SET @manager_wang := '王雨婷';
SET @manager_sun := '孙志伟';

-- 移动端联调账号：统一给样本会员补上可登录密码 123456
UPDATE t_member
SET password = 'e10adc3949ba59abbe56e057f20f883e'
WHERE id IN (82, 142, 143, 145, 147, 150, 151);

-- 纵向趋势：为 demo 会员补 2025-11 / 2025-12 / 2026-01 连续到检订单
INSERT INTO t_order
    (member_id, orderDate, orderType, orderStatus, setmeal_id, address_id, patientName, patientIdCard,
     appointmentSlot, appointmentCode, suggestionStatus, rescheduleCount)
SELECT src.member_id, src.orderDate, src.orderType, src.orderStatus, src.setmeal_id, src.address_id,
       src.patientName, src.patientIdCard, src.appointmentSlot, src.appointmentCode, src.suggestionStatus,
       src.rescheduleCount
FROM (
    SELECT @demo_member_id AS member_id, '2025-11-22' AS orderDate, '微信预约' AS orderType, '已到诊' AS orderStatus,
           @demo_setmeal_id AS setmeal_id, @demo_address_id AS address_id, @demo_member_name AS patientName,
           @demo_patient_id_card AS patientIdCard, '上午 08:00-09:30' AS appointmentSlot,
           'TJ20251122082A' AS appointmentCode, 'APPROVED' AS suggestionStatus, 0 AS rescheduleCount
    UNION ALL
    SELECT @demo_member_id, '2025-12-18', '微信预约', '已到诊',
           @demo_setmeal_id, @demo_address_id, @demo_member_name, @demo_patient_id_card,
           '上午 08:00-09:30', 'TJ20251218082A', 'APPROVED', 0
) src
LEFT JOIN t_order o ON o.appointmentCode = src.appointmentCode
WHERE src.member_id IS NOT NULL
  AND src.setmeal_id IS NOT NULL
  AND src.address_id IS NOT NULL
  AND o.id IS NULL;

SET @demo_order_202511_id := (
    SELECT id FROM t_order WHERE appointmentCode = 'TJ20251122082A' LIMIT 1
);
SET @demo_order_202512_id := (
    SELECT id FROM t_order WHERE appointmentCode = 'TJ20251218082A' LIMIT 1
);
SET @demo_order_202601_id := (
    SELECT id
    FROM t_order
    WHERE appointmentCode = 'TJ202601160128'
    LIMIT 1
);

INSERT INTO t_health_report
    (order_id, member_id, report_no, report_date, report_status, risk_level, abnormal_count, indicator_count,
     overall_summary, abnormal_summary, key_indicators, institution_name, published_time, published_by, query_count,
     version_no, created_time, updated_time)
SELECT src.order_id, src.member_id, src.report_no, src.report_date, src.report_status, src.risk_level,
       src.abnormal_count, src.indicator_count, src.overall_summary, src.abnormal_summary, src.key_indicators,
       src.institution_name, src.published_time, src.published_by, src.query_count, src.version_no,
       src.created_time, src.updated_time
FROM (
    SELECT @demo_order_202511_id AS order_id, @demo_member_id AS member_id,
           'HB-RPT-DEMO-20251122-82' AS report_no, '2025-11-22' AS report_date,
           '已发布' AS report_status, '高风险' AS risk_level, 4 AS abnormal_count, 4 AS indicator_count,
           '体重、血脂、空腹血糖均偏高，存在明显代谢风险，建议立即启动饮食和运动干预。' AS overall_summary,
           '空腹血糖、总胆固醇、BMI 和谷丙转氨酶均高于参考范围。' AS abnormal_summary,
           '空腹血糖 6.80 mmol/L；总胆固醇 6.45 mmol/L；BMI 27.40；ALT 42 U/L' AS key_indicators,
           (SELECT addressName FROM t_address WHERE id = @demo_address_id) AS institution_name,
           '2025-11-22 18:20:00' AS published_time, '成都街道卫生处体检中心' AS published_by, 3 AS query_count,
           1 AS version_no, '2025-11-22 18:10:00' AS created_time, '2025-11-22 18:20:00' AS updated_time
    UNION ALL
    SELECT @demo_order_202512_id, @demo_member_id,
           'HB-RPT-DEMO-20251218-82', '2025-12-18',
           '已发布', '中风险', 3, 4,
           '经过 4 周饮食控制后空腹血糖和转氨酶略有改善，但血脂和 BMI 仍需持续控制。',
           '总胆固醇、BMI 和空腹血糖仍高于参考范围。',
           '空腹血糖 6.15 mmol/L；总胆固醇 5.98 mmol/L；BMI 26.60；ALT 34 U/L',
           (SELECT addressName FROM t_address WHERE id = @demo_address_id),
           '2025-12-18 18:15:00', '成都街道卫生处体检中心', 4, 1, '2025-12-18 18:08:00', '2025-12-18 18:15:00'
    UNION ALL
    SELECT @demo_order_202601_id, @demo_member_id,
           'HB-RPT-DEMO-20260116-82', '2026-01-16',
           '已发布', '中风险', 2, 4,
           '整体指标继续改善，血糖已接近正常，但 BMI 与胆固醇仍高于理想值。',
           '总胆固醇和 BMI 仍需继续控制。',
           '空腹血糖 5.72 mmol/L；总胆固醇 5.42 mmol/L；BMI 25.80；ALT 31 U/L',
           (SELECT addressName FROM t_address WHERE id = @demo_address_id),
           '2026-01-16 16:35:00', '成都街道卫生处体检中心', 5, 1, '2026-01-16 16:25:00', '2026-01-16 16:35:00'
) src
LEFT JOIN t_health_report r ON r.report_no = src.report_no
WHERE src.order_id IS NOT NULL
  AND r.id IS NULL;

SET @demo_report_202511_id := (
    SELECT id FROM t_health_report WHERE report_no = 'HB-RPT-DEMO-20251122-82' LIMIT 1
);
SET @demo_report_202512_id := (
    SELECT id FROM t_health_report WHERE report_no = 'HB-RPT-DEMO-20251218-82' LIMIT 1
);
SET @demo_report_202601_id := (
    SELECT id FROM t_health_report WHERE report_no = 'HB-RPT-DEMO-20260116-82' LIMIT 1
);
SET @demo_report_202602_id := (
    SELECT id FROM t_health_report WHERE report_no = 'HB-RPT-DEMO-20260220-82' LIMIT 1
);

INSERT INTO t_health_report_version
    (report_id, version_no, report_status, risk_level, abnormal_count, indicator_count, overall_summary,
     abnormal_summary, operation_type, operation_by, change_note, created_time)
SELECT src.report_id, src.version_no, src.report_status, src.risk_level, src.abnormal_count, src.indicator_count,
       src.overall_summary, src.abnormal_summary, src.operation_type, src.operation_by, src.change_note,
       src.created_time
FROM (
    SELECT @demo_report_202511_id AS report_id, 1 AS version_no, '已发布' AS report_status, '高风险' AS risk_level,
           4 AS abnormal_count, 4 AS indicator_count,
           '首次建立完整代谢风险档案，建议立即介入。' AS overall_summary,
           '血糖、血脂、BMI、肝功能均偏高。' AS abnormal_summary,
           'PUBLISH' AS operation_type, @manager_wang AS operation_by,
           '历史趋势样本：高风险阶段' AS change_note, '2025-11-22 18:20:00' AS created_time
    UNION ALL
    SELECT @demo_report_202512_id, 1, '已发布', '中风险', 3, 4,
           '第二次复查显示指标开始改善。', '胆固醇、BMI、血糖仍偏高。',
           'PUBLISH', @manager_wang, '历史趋势样本：干预 1 个月后', '2025-12-18 18:15:00'
    UNION ALL
    SELECT @demo_report_202601_id, 1, '已发布', '中风险', 2, 4,
           '春节前复查结果继续向好。', '胆固醇和 BMI 仍需继续观察。',
           'PUBLISH', @manager_wang, '历史趋势样本：干预 2 个月后', '2026-01-16 16:35:00'
) src
LEFT JOIN t_health_report_version v
       ON v.report_id = src.report_id
      AND v.version_no = src.version_no
WHERE src.report_id IS NOT NULL
  AND v.id IS NULL;

INSERT INTO t_health_report_item
    (report_id, member_id, indicator_code, indicator_name, value_num, value_text, unit, ref_min, ref_max, is_abnormal, created_time)
SELECT src.report_id, src.member_id, src.indicator_code, src.indicator_name, src.value_num, src.value_text,
       src.unit, src.ref_min, src.ref_max, src.is_abnormal, src.created_time
FROM (
    SELECT @demo_report_202511_id AS report_id, @demo_member_id AS member_id, 'GLU' AS indicator_code, '空腹血糖' AS indicator_name,
           6.80 AS value_num, NULL AS value_text, 'mmol/L' AS unit, 3.90 AS ref_min, 6.10 AS ref_max, 1 AS is_abnormal,
           '2025-11-22 18:12:00' AS created_time
    UNION ALL
    SELECT @demo_report_202511_id, @demo_member_id, 'TC', '总胆固醇', 6.45, NULL, 'mmol/L', 3.10, 5.20, 1, '2025-11-22 18:12:00'
    UNION ALL
    SELECT @demo_report_202511_id, @demo_member_id, 'BMI', '体质指数', 27.40, NULL, 'kg/m2', 18.50, 23.90, 1, '2025-11-22 18:12:00'
    UNION ALL
    SELECT @demo_report_202511_id, @demo_member_id, 'ALT', '谷丙转氨酶', 42.00, NULL, 'U/L', 0.00, 40.00, 1, '2025-11-22 18:12:00'
    UNION ALL
    SELECT @demo_report_202512_id, @demo_member_id, 'GLU', '空腹血糖', 6.15, NULL, 'mmol/L', 3.90, 6.10, 1, '2025-12-18 18:09:00'
    UNION ALL
    SELECT @demo_report_202512_id, @demo_member_id, 'TC', '总胆固醇', 5.98, NULL, 'mmol/L', 3.10, 5.20, 1, '2025-12-18 18:09:00'
    UNION ALL
    SELECT @demo_report_202512_id, @demo_member_id, 'BMI', '体质指数', 26.60, NULL, 'kg/m2', 18.50, 23.90, 1, '2025-12-18 18:09:00'
    UNION ALL
    SELECT @demo_report_202512_id, @demo_member_id, 'ALT', '谷丙转氨酶', 34.00, NULL, 'U/L', 0.00, 40.00, 0, '2025-12-18 18:09:00'
    UNION ALL
    SELECT @demo_report_202601_id, @demo_member_id, 'GLU', '空腹血糖', 5.72, NULL, 'mmol/L', 3.90, 6.10, 0, '2026-01-16 16:26:00'
    UNION ALL
    SELECT @demo_report_202601_id, @demo_member_id, 'TC', '总胆固醇', 5.42, NULL, 'mmol/L', 3.10, 5.20, 1, '2026-01-16 16:26:00'
    UNION ALL
    SELECT @demo_report_202601_id, @demo_member_id, 'BMI', '体质指数', 25.80, NULL, 'kg/m2', 18.50, 23.90, 1, '2026-01-16 16:26:00'
    UNION ALL
    SELECT @demo_report_202601_id, @demo_member_id, 'ALT', '谷丙转氨酶', 31.00, NULL, 'U/L', 0.00, 40.00, 0, '2026-01-16 16:26:00'
) src
LEFT JOIN t_health_report_item i
       ON i.report_id = src.report_id
      AND i.indicator_code = src.indicator_code
WHERE src.report_id IS NOT NULL
  AND i.id IS NULL;

-- 趋势报告对应的历史发布消息与发送日志，形成已读/未读混合样本
INSERT INTO t_member_message
    (member_id, category, title, content, link_type, link_id, link_url, is_read, read_time, created_time)
SELECT src.member_id, src.category, src.title, src.content, src.link_type, src.link_id, src.link_url,
       src.is_read, src.read_time, src.created_time
FROM (
    SELECT @demo_member_id AS member_id, 'REPORT' AS category, '2025-11 体检报告已发布' AS title,
           '2025-11-22 的代谢风险评估报告已生成，建议优先查看异常指标和健康建议。' AS content,
           'REPORT_DETAIL' AS link_type, @demo_report_202511_id AS link_id,
           CONCAT('/pages/health_report_detail.html?reportId=', @demo_report_202511_id) AS link_url,
           1 AS is_read, '2025-11-23 08:10:00' AS read_time, '2025-11-22 18:22:00' AS created_time
    UNION ALL
    SELECT @demo_member_id, 'REPORT', '2025-12 复查报告已发布',
           '2025-12-18 的复查报告已发布，可查看血糖和血脂改善趋势。',
           'REPORT_DETAIL', @demo_report_202512_id,
           CONCAT('/pages/health_report_detail.html?reportId=', @demo_report_202512_id),
           1, '2025-12-19 08:00:00', '2025-12-18 18:18:00'
    UNION ALL
    SELECT @demo_member_id, 'REPORT', '2026-01 阶段复查报告已发布',
           '2026-01-16 的阶段复查报告已发布，可继续查看 BMI 和胆固醇改善趋势。',
           'REPORT_DETAIL', @demo_report_202601_id,
           CONCAT('/pages/health_report_detail.html?reportId=', @demo_report_202601_id),
           1, '2026-01-17 08:20:00', '2026-01-16 16:40:00'
    UNION ALL
    SELECT @demo_member_id, 'CONSULT', '紧急咨询已有回复',
           '健康管理师已回复你关于家属血压波动的紧急咨询，请尽快查看。',
           'CONSULT_CENTER', NULL, '/pages/consult_center.html',
           0, NULL, '2026-03-21 09:32:00'
) src
LEFT JOIN t_member_message m
       ON m.member_id = src.member_id
      AND m.title = src.title
      AND IFNULL(m.link_id, 0) = IFNULL(src.link_id, 0)
WHERE src.member_id IS NOT NULL
  AND m.id IS NULL;

INSERT INTO t_message_send_log
    (template_code, channel, member_id, recipient, category, link_type, link_id, link_url, title, content, status, fail_reason,
     retry_count, last_retry_time, created_time, updated_time)
SELECT src.template_code, src.channel, src.member_id, src.recipient, src.category, src.link_type, src.link_id, src.link_url,
       src.title, src.content, src.status, src.fail_reason, src.retry_count, src.last_retry_time, src.created_time, src.updated_time
FROM (
    SELECT 'REPORT_READY' AS template_code, 'IN_APP' AS channel, @demo_member_id AS member_id, NULL AS recipient,
           'REPORT' AS category, 'REPORT_DETAIL' AS link_type, @demo_report_202511_id AS link_id,
           CONCAT('/pages/health_report_detail.html?reportId=', @demo_report_202511_id) AS link_url,
           '2025-11 体检报告已发布' AS title, '您的 2025-11 体检报告已发布，请及时查看异常指标和管理建议。' AS content,
           'SUCCESS' AS status, '' AS fail_reason, 0 AS retry_count, NULL AS last_retry_time,
           '2025-11-22 18:22:00' AS created_time, '2025-11-22 18:22:00' AS updated_time
    UNION ALL
    SELECT 'REPORT_READY', 'IN_APP', @demo_member_id, NULL,
           'REPORT', 'REPORT_DETAIL', @demo_report_202512_id,
           CONCAT('/pages/health_report_detail.html?reportId=', @demo_report_202512_id),
           '2025-12 复查报告已发布', '您的 2025-12 复查报告已发布，请查看趋势变化。',
           'SUCCESS', '', 0, NULL, '2025-12-18 18:18:00', '2025-12-18 18:18:00'
    UNION ALL
    SELECT 'CONSULT_REPLY', 'IN_APP', @demo_member_id, NULL,
           'CONSULT', 'CONSULT_CENTER', NULL, '/pages/consult_center.html',
           '紧急咨询已有回复', '健康管理师已回复紧急咨询，请尽快查看。',
           'SUCCESS', '', 0, NULL, '2026-03-21 09:32:00', '2026-03-21 09:32:00'
    UNION ALL
    SELECT 'FOLLOWUP_REMINDER_DISABLED', 'EMAIL', 151, 'sample13j@demo.com',
           'SYSTEM', NULL, NULL, NULL,
           '随访提醒模板已停用', '该模板已停用，当前记录用于后台通知异常状态联调。',
           'FAILED', '模板已停用，未触发发送', 0, NULL, '2026-03-21 08:50:00', '2026-03-21 08:50:00'
) src
LEFT JOIN t_message_send_log l
       ON l.template_code = src.template_code
      AND IFNULL(l.member_id, 0) = IFNULL(src.member_id, 0)
      AND l.channel = src.channel
      AND l.title = src.title
WHERE l.id IS NULL;

-- 历史访问日志与审核记录，支持报告后台和用户端联调
INSERT INTO t_health_report_access_log
    (report_id, member_id, operator, role, action, channel, remark, created_time)
SELECT src.report_id, src.member_id, src.operator, src.role, src.action, src.channel, src.remark, src.created_time
FROM (
    SELECT @demo_report_202511_id AS report_id, @demo_member_id AS member_id, @demo_member_phone AS operator,
           'MEMBER' AS role, 'VIEW_DETAIL' AS action, 'MOBILE' AS channel, '' AS remark, '2025-11-23 08:08:00' AS created_time
    UNION ALL
    SELECT @demo_report_202511_id, @demo_member_id, @demo_member_phone, 'MEMBER', 'PDF_DOWNLOAD', 'MOBILE',
           'history-report-download', '2025-11-23 08:09:00'
    UNION ALL
    SELECT @demo_report_202512_id, @demo_member_id, @demo_member_phone, 'MEMBER', 'VIEW_DETAIL', 'MOBILE',
           '', '2025-12-19 07:55:00'
    UNION ALL
    SELECT @demo_report_202601_id, @demo_member_id, 'admin', 'ADMIN', 'EXPORT', 'BACKEND',
           '用于后台导出联调', '2026-01-17 10:15:00'
) src
LEFT JOIN t_health_report_access_log a
       ON a.report_id = src.report_id
      AND a.action = src.action
      AND a.created_time = src.created_time
WHERE src.report_id IS NOT NULL
  AND a.id IS NULL;

INSERT INTO t_health_report_audit
    (report_id, audit_status, auditor, signature, remark, audit_time)
SELECT src.report_id, src.audit_status, src.auditor, src.signature, src.remark, src.audit_time
FROM (
    SELECT @demo_report_202511_id AS report_id, 'APPROVED' AS audit_status, @manager_wang AS auditor,
           @manager_wang AS signature, '历史高风险报告审核通过' AS remark, '2025-11-22 18:18:00' AS audit_time
    UNION ALL
    SELECT @demo_report_202512_id, 'APPROVED', @manager_wang, @manager_wang,
           '复查报告审核通过', '2025-12-18 18:12:00'
    UNION ALL
    SELECT @demo_report_202601_id, 'APPROVED', @manager_wang, @manager_wang,
           '阶段复查报告审核通过', '2026-01-16 16:32:00'
) src
LEFT JOIN t_health_report_audit a
       ON a.report_id = src.report_id
      AND a.audit_status = src.audit_status
      AND a.audit_time = src.audit_time
WHERE src.report_id IS NOT NULL
  AND a.id IS NULL;

-- 连续随访：补齐历史 done/closed 样本
INSERT INTO t_followup_task
    (member_id, report_id, manager_name, risk_level, due_date, status, goal, created_time, updated_time, done_time, done_note)
SELECT src.member_id, src.report_id, src.manager_name, src.risk_level, src.due_date, src.status, src.goal,
       src.created_time, src.updated_time, src.done_time, src.done_note
FROM (
    SELECT @demo_member_id AS member_id, @demo_report_202511_id AS report_id, @manager_wang AS manager_name,
           '高风险' AS risk_level, '2025-12-15' AS due_date, 'DONE' AS status,
           '完成 4 周控糖饮食记录并减少含糖饮料摄入' AS goal,
           '2025-11-23 09:00:00' AS created_time, '2025-12-16 18:20:00' AS updated_time,
           '2025-12-16 18:20:00' AS done_time, '已建立连续饮食记录，甜饮频率明显下降。' AS done_note
    UNION ALL
    SELECT @demo_member_id, @demo_report_202512_id, @manager_wang,
           '中风险', '2026-01-10', 'DONE',
           '保持每周 4 次快走并完成 2 次体重复盘',
           '2025-12-19 09:10:00', '2026-01-08 19:10:00', '2026-01-08 19:10:00',
           '体重较 11 月下降 2.1kg，已能稳定执行快走计划。'
    UNION ALL
    SELECT 150, 10, '周宏斌',
           '中风险', '2026-03-20', 'CLOSED',
           '完成阶段性睡眠和血压管理计划',
           '2026-03-13 18:00:00', '2026-03-20 18:30:00', NULL,
           '阶段目标达成，转入月度回顾。'
) src
LEFT JOIN t_followup_task t
       ON t.member_id = src.member_id
      AND t.goal = src.goal
WHERE src.member_id IS NOT NULL
  AND t.id IS NULL;

SET @demo_followup_202511_id := (
    SELECT id
    FROM t_followup_task
    WHERE member_id = @demo_member_id
      AND goal = '完成 4 周控糖饮食记录并减少含糖饮料摄入'
    LIMIT 1
);
SET @demo_followup_202512_id := (
    SELECT id
    FROM t_followup_task
    WHERE member_id = @demo_member_id
      AND goal = '保持每周 4 次快走并完成 2 次体重复盘'
    LIMIT 1
);

INSERT INTO t_followup_record
    (task_id, member_id, manager_name, record_time, result_score, result_level, note, ai_script, created_time)
SELECT src.task_id, src.member_id, src.manager_name, src.record_time, src.result_score, src.result_level,
       src.note, src.ai_script, src.created_time
FROM (
    SELECT @demo_followup_202511_id AS task_id, @demo_member_id AS member_id, @manager_wang AS manager_name,
           '2025-12-16 18:20:00' AS record_time, 68 AS result_score, '一般' AS result_level,
           '已基本戒掉甜饮，但夜宵控制仍不稳定，建议继续加强晚餐结构调整。' AS note,
           '围绕甜饮替换、夜宵频率、体重波动和执行阻力进行追问。' AS ai_script,
           '2025-12-16 18:20:00' AS created_time
    UNION ALL
    SELECT @demo_followup_202512_id, @demo_member_id, @manager_wang,
           '2026-01-08 19:10:00', 79, '改善',
           '运动频次已稳定，体重继续下降，建议进入维持阶段并强化春节饮食管理。',
           '重点确认节假日前后的饮食计划、运动安排和复查时间。', '2026-01-08 19:10:00'
) src
LEFT JOIN t_followup_record r
       ON r.task_id = src.task_id
WHERE src.task_id IS NOT NULL
  AND r.id IS NULL;

-- 干预计划异常态：给 member 150 补一个 CLOSED 样本
INSERT INTO t_intervention_plan
    (member_id, food_plan, sport_plan, comment, updated_by, updated_time, status, goal_achieved, achieved_note, close_reason, close_by, close_time)
VALUES
    (150,
     '工作日控制夜宵和高盐外卖，晚餐增加蔬菜和优质蛋白。',
     '每周 4 次快走 + 1 次拉伸恢复。',
     '阶段性睡眠和血压管理任务已完成，转入月度维护。',
     '周宏斌', '2026-03-20 18:30:00', 'CLOSED', 1,
     '近两周家庭血压记录稳定，睡眠时长提升到 7 小时左右。',
     '阶段目标达成，转入月度回顾。', '周宏斌', '2026-03-20 18:30:00')
ON DUPLICATE KEY UPDATE
    food_plan = VALUES(food_plan),
    sport_plan = VALUES(sport_plan),
    comment = VALUES(comment),
    updated_by = VALUES(updated_by),
    updated_time = VALUES(updated_time),
    status = VALUES(status),
    goal_achieved = VALUES(goal_achieved),
    achieved_note = VALUES(achieved_note),
    close_reason = VALUES(close_reason),
    close_by = VALUES(close_by),
    close_time = VALUES(close_time);

INSERT INTO t_intervention_plan_record
    (member_id, version_no, food_plan, sport_plan, comment, updated_by, updated_time, change_reason, status, goal_achieved, achieved_note, close_reason, close_by, close_time)
SELECT src.member_id, src.version_no, src.food_plan, src.sport_plan, src.comment, src.updated_by, src.updated_time,
       src.change_reason, src.status, src.goal_achieved, src.achieved_note, src.close_reason, src.close_by, src.close_time
FROM (
    SELECT 150 AS member_id, 2 AS version_no,
           '工作日控制夜宵和高盐外卖，晚餐增加蔬菜和优质蛋白。' AS food_plan,
           '每周 4 次快走 + 1 次拉伸恢复。' AS sport_plan,
           '根据 3 月复盘结果结束强化干预。' AS comment,
           '周宏斌' AS updated_by, '2026-03-20 18:30:00' AS updated_time,
           '阶段目标达成后关闭计划' AS change_reason, 'CLOSED' AS status, 1 AS goal_achieved,
           '近两周家庭血压记录稳定，睡眠时长提升到 7 小时左右。' AS achieved_note,
           '阶段目标达成，转入月度回顾。' AS close_reason, '周宏斌' AS close_by, '2026-03-20 18:30:00' AS close_time
) src
LEFT JOIN t_intervention_plan_record r
       ON r.member_id = src.member_id
      AND r.version_no = src.version_no
WHERE r.id IS NULL;

SET @plan150_record_v2_id := (
    SELECT id FROM t_intervention_plan_record WHERE member_id = 150 AND version_no = 2 LIMIT 1
);

INSERT INTO t_intervention_feedback
    (record_id, member_id, confirm_status, feedback_text, feedback_time)
SELECT @plan150_record_v2_id, 150, '已确认',
       '本阶段计划执行压力可控，睡眠和血压都更稳定，愿意转入每月复盘。', '2026-03-20 19:10:00'
FROM dual
WHERE @plan150_record_v2_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM t_intervention_feedback WHERE record_id = @plan150_record_v2_id AND member_id = 150
);

-- 咨询中心：增加 1 条 URGENT 会话和未读回复
INSERT INTO t_consult_session
    (member_id, manager_name, status, priority, ticket_no, created_time, last_msg_time, last_reply_time)
SELECT @demo_member_id, @manager_wang, 'OPEN', 'URGENT', 'CS202603210082U',
       '2026-03-21 09:10:00', '2026-03-21 09:30:00', '2026-03-21 09:30:00'
FROM dual
WHERE NOT EXISTS (
    SELECT 1 FROM t_consult_session WHERE ticket_no = 'CS202603210082U'
);

SET @consult_urgent_id := (
    SELECT id FROM t_consult_session WHERE ticket_no = 'CS202603210082U' LIMIT 1
);

INSERT INTO t_consult_message
    (session_id, sender_role, sender_id, sender_name, content, is_read, created_time)
SELECT src.session_id, src.sender_role, src.sender_id, src.sender_name, src.content, src.is_read, src.created_time
FROM (
    SELECT @consult_urgent_id AS session_id, 'MEMBER' AS sender_role, @demo_member_id AS sender_id,
           @demo_member_name AS sender_name, '父亲昨晚血压波动到 155/98，需要今天直接加号复查吗？' AS content,
           1 AS is_read, '2026-03-21 09:10:00' AS created_time
    UNION ALL
    SELECT @consult_urgent_id, 'MANAGER', NULL, @manager_wang,
           '建议今天先复测 2 次并记录结果，如持续高于 150/95 或伴头晕胸闷，请尽快到院或就近就医。', 0,
           '2026-03-21 09:30:00'
) src
LEFT JOIN t_consult_message m
       ON m.session_id = src.session_id
      AND m.sender_role = src.sender_role
      AND m.content = src.content
WHERE src.session_id IS NOT NULL
  AND m.id IS NULL;

-- 资源管理异常态：增加 1 位停用医生，便于后台筛选 ACTIVE/INACTIVE
SET @dept_manage_id := (SELECT id FROM t_department WHERE name = '健康管理门诊' LIMIT 1);

INSERT INTO t_doctor
    (department_id, name, title, phone, status, created_time, updated_time)
SELECT @dept_manage_id, '高敏', '主治医师', '028-85501241', 'INACTIVE', NOW(), NOW()
FROM dual
WHERE @dept_manage_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM t_doctor WHERE department_id = @dept_manage_id AND name = '高敏'
);

-- 后台模板管理异常态：增加停用模板/停用提示词
INSERT INTO t_message_template
    (code, name, category, channel, sms_template_code, title_tpl, content_tpl, enabled, created_time, updated_time)
VALUES
    ('FOLLOWUP_REMINDER_DISABLED', '停用-随访提醒模板', 'SYSTEM', 'EMAIL', 'SMS_FOLLOWUP_REMINDER', '随访提醒',
     '您有一条新的随访提醒：${content}', 0, NOW(), NOW())
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    category = VALUES(category),
    channel = VALUES(channel),
    sms_template_code = VALUES(sms_template_code),
    title_tpl = VALUES(title_tpl),
    content_tpl = VALUES(content_tpl),
    enabled = VALUES(enabled),
    updated_time = NOW();

INSERT INTO t_prompt_template
    (code, name, scene, system_tpl, user_tpl, enabled, created_time, updated_time)
VALUES
    ('AI_HEALTH_CHAT_LEGACY', '停用-旧版健康问答模板', 'HEALTH_CHAT',
     '你是旧版健康顾问助手，仅用于后台停用模板联调。', '用户问题：${question}', 0, NOW(), NOW())
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    scene = VALUES(scene),
    system_tpl = VALUES(system_tpl),
    user_tpl = VALUES(user_tpl),
    enabled = VALUES(enabled),
    updated_time = NOW();

-- 预约异常：新增 demo 会员取消样本、待审核样本、已驳回样本
INSERT INTO t_order
    (member_id, orderDate, orderType, orderStatus, setmeal_id, address_id, patientName, patientIdCard,
     appointmentSlot, appointmentCode, cancelTime, cancelReason, suggestionStatus, suggestionAuditBy,
     suggestionAuditTime, suggestionAuditRemark, rescheduleCount, rescheduleTime, rescheduleReason)
SELECT src.member_id, src.orderDate, src.orderType, src.orderStatus, src.setmeal_id, src.address_id, src.patientName,
       src.patientIdCard, src.appointmentSlot, src.appointmentCode, src.cancelTime, src.cancelReason, src.suggestionStatus,
       src.suggestionAuditBy, src.suggestionAuditTime, src.suggestionAuditRemark, src.rescheduleCount, src.rescheduleTime,
       src.rescheduleReason
FROM (
    SELECT @demo_member_id AS member_id, '2026-04-06' AS orderDate, '微信预约' AS orderType, '已取消' AS orderStatus,
           @demo_setmeal_id AS setmeal_id, @demo_address_id AS address_id, @demo_member_name AS patientName,
           @demo_patient_id_card AS patientIdCard, '上午 08:00-09:30' AS appointmentSlot,
           'TJ20260406082C' AS appointmentCode, '2026-03-21 08:40:00' AS cancelTime,
           '临时出差，无法按时到诊' AS cancelReason, 'APPROVED' AS suggestionStatus,
           @manager_wang AS suggestionAuditBy, '2026-03-20 19:00:00' AS suggestionAuditTime,
           '预约通过' AS suggestionAuditRemark, 0 AS rescheduleCount, NULL AS rescheduleTime, NULL AS rescheduleReason
    UNION ALL
    SELECT 151, '2026-04-08', '微信预约', '未到诊',
           @demo_setmeal_id, @demo_address_id, '机构13样本J', '510101196803020105',
           '下午 13:30-15:00', 'TJ20260408151P', NULL, NULL, 'PENDING',
           NULL, NULL, NULL, 0, NULL, NULL
    UNION ALL
    SELECT 143, '2026-04-09', '微信预约', '已取消',
           25, 13, '机构13样本B', '510101198805080022',
           '上午 08:00-09:30', 'TJ20260409143R', '2026-03-21 10:20:00',
           '预约建议未通过，已改约其他时段' AS cancelReason, 'REJECTED',
           '李茂文', '2026-03-21 10:15:00', '晨间容量已满，建议改约 4 月 10 日下午',
           0, NULL, NULL
) src
LEFT JOIN t_order o ON o.appointmentCode = src.appointmentCode
WHERE src.member_id IS NOT NULL
  AND src.setmeal_id IS NOT NULL
  AND src.address_id IS NOT NULL
  AND o.id IS NULL;

SET @demo_cancel_order_id := (
    SELECT id FROM t_order WHERE appointmentCode = 'TJ20260406082C' LIMIT 1
);

INSERT INTO t_member_message
    (member_id, category, title, content, link_type, link_id, link_url, is_read, read_time, created_time)
SELECT @demo_member_id, 'ORDER', '预约已取消',
       '2026-04-06 的预约已取消，原因：临时出差，无法按时到诊。', 'ORDER_DETAIL', @demo_cancel_order_id,
       CONCAT('/pages/order_detail.html?orderId=', @demo_cancel_order_id), 0, NULL, '2026-03-21 08:40:00'
FROM dual
WHERE @demo_cancel_order_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM t_member_message
    WHERE member_id = @demo_member_id
      AND title = '预约已取消'
      AND link_id = @demo_cancel_order_id
);

-- 补一条咨询与预约评价样本，支持满意度联调
INSERT INTO t_member_feedback
    (member_id, biz_type, biz_id, score, comment, created_time, updated_time)
SELECT @demo_member_id, 'CONSULT', @consult_urgent_id, 5,
       '回复及时，建议明确，适合紧急问题快速确认。', '2026-03-21 10:00:00', '2026-03-21 10:00:00'
FROM dual
WHERE @consult_urgent_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1
    FROM t_member_feedback
    WHERE member_id = @demo_member_id
      AND biz_type = 'CONSULT'
      AND biz_id = @consult_urgent_id
);
