-- Health Boot migration
-- Date: 2026-03-21
-- Purpose: 补齐更贴近真实系统使用的时间序列数据、异常场景样本和联调账号

SET NAMES utf8mb4;

SET @pwd_123456 := 'e10adc3949ba59abbe56e057f20f883e';

UPDATE t_member
SET password = @pwd_123456
WHERE id IN (82, 142, 143, 145, 147, 150, 151);

SET @demo_member_id := 82;
SET @demo_member_name := COALESCE((SELECT name FROM t_member WHERE id = @demo_member_id), '演示会员A');
SET @demo_phone := COALESCE((SELECT phoneNumber FROM t_member WHERE id = @demo_member_id), '13035059310');
SET @demo_manager_name := COALESCE((SELECT NULLIF(healthmanager, '') FROM t_member WHERE id = @demo_member_id), '王雨婷');
SET @demo_patient_id_card := COALESCE(
    (SELECT patientIdCard FROM t_order WHERE member_id = @demo_member_id AND patientIdCard IS NOT NULL ORDER BY id DESC LIMIT 1),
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
SET @demo_address_name := COALESCE(
    (SELECT addressName FROM t_address WHERE id = @demo_address_id),
    '成都街道卫生处'
);
SET @member150_manager_name := COALESCE((SELECT NULLIF(healthmanager, '') FROM t_member WHERE id = 150), '周宏斌');

-- 1) 连续 4 个月的 demo 会员体检轨迹：11月 -> 12月 -> 1月 -> 2月持续改善
INSERT INTO t_order
    (member_id, orderDate, orderType, orderStatus, setmeal_id, address_id, patientName, patientIdCard,
     appointmentSlot, appointmentCode, suggestionStatus, rescheduleCount)
SELECT @demo_member_id, '2025-11-22', '微信预约', '已到诊', @demo_setmeal_id, @demo_address_id,
       @demo_member_name, @demo_patient_id_card, '上午 08:00-09:30', 'TJ20251122082A', 'APPROVED', 0
FROM dual
WHERE @demo_setmeal_id IS NOT NULL
  AND @demo_address_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM t_order WHERE appointmentCode = 'TJ20251122082A'
);

INSERT INTO t_order
    (member_id, orderDate, orderType, orderStatus, setmeal_id, address_id, patientName, patientIdCard,
     appointmentSlot, appointmentCode, suggestionStatus, rescheduleCount)
SELECT @demo_member_id, '2025-12-18', '微信预约', '已到诊', @demo_setmeal_id, @demo_address_id,
       @demo_member_name, @demo_patient_id_card, '上午 08:00-09:30', 'TJ20251218082A', 'APPROVED', 0
FROM dual
WHERE @demo_setmeal_id IS NOT NULL
  AND @demo_address_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM t_order WHERE appointmentCode = 'TJ20251218082A'
);

SET @demo_order_202511_id := (SELECT id FROM t_order WHERE appointmentCode = 'TJ20251122082A' LIMIT 1);
SET @demo_order_202512_id := (SELECT id FROM t_order WHERE appointmentCode = 'TJ20251218082A' LIMIT 1);
SET @demo_order_202601_id := (SELECT id FROM t_order WHERE appointmentCode = 'TJ202601160128' LIMIT 1);
SET @demo_order_202602_id := (SELECT id FROM t_order WHERE appointmentCode = 'TJ202602200129' LIMIT 1);

INSERT INTO t_health_report
    (order_id, member_id, report_no, report_date, report_status, risk_level, abnormal_count, indicator_count,
     overall_summary, abnormal_summary, key_indicators, institution_name, published_time, published_by, query_count,
     version_no, created_time, updated_time)
SELECT @demo_order_202511_id, @demo_member_id, 'HB-RPT-DEMO-20251122-82', '2025-11-22', '已发布', '高风险', 3, 4,
       '体重、血糖和血脂均高于理想范围，建议尽快启动饮食与运动联合干预。',
       '空腹血糖、总胆固醇、BMI 高于参考范围。',
       '空腹血糖 6.80 mmol/L；总胆固醇 6.45 mmol/L；BMI 27.40',
       @demo_address_name, '2025-11-22 17:40:00', '成都街道卫生处体检中心', 5, 1,
       '2025-11-22 17:30:00', '2025-11-22 17:40:00'
FROM dual
WHERE @demo_order_202511_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM t_health_report WHERE report_no = 'HB-RPT-DEMO-20251122-82'
);

INSERT INTO t_health_report
    (order_id, member_id, report_no, report_date, report_status, risk_level, abnormal_count, indicator_count,
     overall_summary, abnormal_summary, key_indicators, institution_name, published_time, published_by, query_count,
     version_no, created_time, updated_time)
SELECT @demo_order_202512_id, @demo_member_id, 'HB-RPT-DEMO-20251218-82', '2025-12-18', '已发布', '中风险', 3, 4,
       '经过 4 周干预后，血糖和血脂较上月回落，但 BMI 仍偏高，需继续保持减重节奏。',
       '总胆固醇、BMI 和空腹血糖仍高于理想范围，但已较上月改善。',
       '空腹血糖 6.12 mmol/L；总胆固醇 5.98 mmol/L；BMI 26.60',
       @demo_address_name, '2025-12-18 17:45:00', '成都街道卫生处体检中心', 6, 1,
       '2025-12-18 17:20:00', '2025-12-18 17:45:00'
FROM dual
WHERE @demo_order_202512_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM t_health_report WHERE report_no = 'HB-RPT-DEMO-20251218-82'
);

INSERT INTO t_health_report
    (order_id, member_id, report_no, report_date, report_status, risk_level, abnormal_count, indicator_count,
     overall_summary, abnormal_summary, key_indicators, institution_name, published_time, published_by, query_count,
     version_no, created_time, updated_time)
SELECT @demo_order_202601_id, @demo_member_id, 'HB-RPT-DEMO-20260116-82', '2026-01-16', '已发布', '中风险', 2, 4,
       '春节前复查结果继续向好，血糖已回到临界范围附近，仍需稳住体重和胆固醇。',
       'BMI 和总胆固醇仍轻度偏高，建议继续控制晚餐主食和油脂摄入。',
       '空腹血糖 5.72 mmol/L；总胆固醇 5.42 mmol/L；BMI 25.80',
       @demo_address_name, '2026-01-16 16:15:00', '成都街道卫生处体检中心', 7, 1,
       '2026-01-16 16:05:00', '2026-01-16 16:15:00'
FROM dual
WHERE @demo_order_202601_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM t_health_report WHERE report_no = 'HB-RPT-DEMO-20260116-82'
);

SET @demo_report_202511_id := (SELECT id FROM t_health_report WHERE report_no = 'HB-RPT-DEMO-20251122-82' LIMIT 1);
SET @demo_report_202512_id := (SELECT id FROM t_health_report WHERE report_no = 'HB-RPT-DEMO-20251218-82' LIMIT 1);
SET @demo_report_202601_id := (SELECT id FROM t_health_report WHERE report_no = 'HB-RPT-DEMO-20260116-82' LIMIT 1);
SET @demo_report_202602_id := (SELECT id FROM t_health_report WHERE report_no = 'HB-RPT-DEMO-20260220-82' LIMIT 1);

INSERT INTO t_health_report_version
    (report_id, version_no, report_status, risk_level, abnormal_count, indicator_count, overall_summary,
     abnormal_summary, operation_type, operation_by, change_note, created_time)
SELECT src.report_id, src.version_no, src.report_status, src.risk_level, src.abnormal_count, src.indicator_count,
       src.overall_summary, src.abnormal_summary, src.operation_type, src.operation_by, src.change_note, src.created_time
FROM (
    SELECT @demo_report_202511_id AS report_id, 1 AS version_no, '已发布' AS report_status, '高风险' AS risk_level,
           3 AS abnormal_count, 4 AS indicator_count,
           '首次建立 demo 会员趋势档案，作为血糖血脂联合管理起点。' AS overall_summary,
           '空腹血糖、总胆固醇、BMI 超参考范围。' AS abnormal_summary,
           'PUBLISH' AS operation_type, @demo_manager_name AS operation_by,
           '补录 2025-11 趋势数据' AS change_note, '2025-11-22 17:40:00' AS created_time
    UNION ALL
    SELECT @demo_report_202512_id, 1, '已发布', '中风险', 3, 4,
           '连续干预 4 周后，血脂和血糖均较上月改善。', '总胆固醇、BMI、空腹血糖仍需关注。',
           'PUBLISH', @demo_manager_name, '补录 2025-12 趋势数据', '2025-12-18 17:45:00'
    UNION ALL
    SELECT @demo_report_202601_id, 1, '已发布', '中风险', 2, 4,
           '春节前复查结果继续向好，适合作为趋势页中段样本。', 'BMI 和总胆固醇轻度偏高。',
           'PUBLISH', @demo_manager_name, '补录 2026-01 趋势数据', '2026-01-16 16:15:00'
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
           '2025-11-22 17:32:00' AS created_time
    UNION ALL
    SELECT @demo_report_202511_id, @demo_member_id, 'TC', '总胆固醇', 6.45, NULL, 'mmol/L', 3.10, 5.20, 1, '2025-11-22 17:32:00'
    UNION ALL
    SELECT @demo_report_202511_id, @demo_member_id, 'BMI', '体质指数', 27.40, NULL, 'kg/m2', 18.50, 23.90, 1, '2025-11-22 17:32:00'
    UNION ALL
    SELECT @demo_report_202511_id, @demo_member_id, 'ALT', '谷丙转氨酶', 38.00, NULL, 'U/L', 0.00, 40.00, 0, '2025-11-22 17:32:00'
    UNION ALL
    SELECT @demo_report_202512_id, @demo_member_id, 'GLU', '空腹血糖', 6.12, NULL, 'mmol/L', 3.90, 6.10, 1, '2025-12-18 17:22:00'
    UNION ALL
    SELECT @demo_report_202512_id, @demo_member_id, 'TC', '总胆固醇', 5.98, NULL, 'mmol/L', 3.10, 5.20, 1, '2025-12-18 17:22:00'
    UNION ALL
    SELECT @demo_report_202512_id, @demo_member_id, 'BMI', '体质指数', 26.60, NULL, 'kg/m2', 18.50, 23.90, 1, '2025-12-18 17:22:00'
    UNION ALL
    SELECT @demo_report_202512_id, @demo_member_id, 'ALT', '谷丙转氨酶', 34.00, NULL, 'U/L', 0.00, 40.00, 0, '2025-12-18 17:22:00'
    UNION ALL
    SELECT @demo_report_202601_id, @demo_member_id, 'GLU', '空腹血糖', 5.72, NULL, 'mmol/L', 3.90, 6.10, 0, '2026-01-16 16:08:00'
    UNION ALL
    SELECT @demo_report_202601_id, @demo_member_id, 'TC', '总胆固醇', 5.42, NULL, 'mmol/L', 3.10, 5.20, 1, '2026-01-16 16:08:00'
    UNION ALL
    SELECT @demo_report_202601_id, @demo_member_id, 'BMI', '体质指数', 25.80, NULL, 'kg/m2', 18.50, 23.90, 1, '2026-01-16 16:08:00'
    UNION ALL
    SELECT @demo_report_202601_id, @demo_member_id, 'ALT', '谷丙转氨酶', 31.00, NULL, 'U/L', 0.00, 40.00, 0, '2026-01-16 16:08:00'
) src
LEFT JOIN t_health_report_item i
       ON i.report_id = src.report_id
      AND i.indicator_code = src.indicator_code
WHERE src.report_id IS NOT NULL
  AND i.id IS NULL;

INSERT INTO t_health_report_audit
    (report_id, audit_status, auditor, signature, remark, audit_time)
SELECT src.report_id, src.audit_status, src.auditor, src.signature, src.remark, src.audit_time
FROM (
    SELECT @demo_report_202511_id AS report_id, 'APPROVED' AS audit_status, @demo_manager_name AS auditor,
           @demo_manager_name AS signature, '趋势样本补录后审核通过' AS remark, '2025-11-22 17:41:00' AS audit_time
    UNION ALL
    SELECT @demo_report_202512_id, 'REJECTED', @demo_manager_name, @demo_manager_name,
           '图表摘要需补充后重新发布', '2025-12-18 17:30:00'
    UNION ALL
    SELECT @demo_report_202512_id, 'APPROVED', @demo_manager_name, @demo_manager_name,
           '补充摘要后重新审核通过', '2025-12-18 17:45:00'
    UNION ALL
    SELECT @demo_report_202601_id, 'APPROVED', @demo_manager_name, @demo_manager_name,
           '春节前复查报告审核通过', '2026-01-16 16:16:00'
) src
LEFT JOIN t_health_report_audit a
       ON a.report_id = src.report_id
      AND a.audit_status = src.audit_status
      AND a.audit_time = src.audit_time
WHERE src.report_id IS NOT NULL
  AND a.id IS NULL;

INSERT INTO t_health_report_access_log
    (report_id, member_id, operator, role, action, channel, remark, created_time)
SELECT src.report_id, src.member_id, src.operator, src.role, src.action, src.channel, src.remark, src.created_time
FROM (
    SELECT @demo_report_202511_id AS report_id, @demo_member_id AS member_id, @demo_phone AS operator,
           'MEMBER' AS role, 'VIEW_DETAIL' AS action, 'MOBILE' AS channel, 'history-trend-open' AS remark,
           '2025-11-23 09:20:00' AS created_time
    UNION ALL
    SELECT @demo_report_202512_id, @demo_member_id, @demo_phone, 'MEMBER', 'PDF_DOWNLOAD', 'MOBILE',
           'history-pdf-download', '2025-12-19 08:50:00'
    UNION ALL
    SELECT @demo_report_202601_id, @demo_member_id, @demo_phone, 'MEMBER', 'SHARE', 'MOBILE',
           'share-to-family', '2026-01-17 20:15:00'
    UNION ALL
    SELECT @demo_report_202601_id, NULL, @demo_manager_name, 'MANAGER', 'VIEW_DETAIL', 'BACKEND',
           'followup-precheck', '2026-01-18 09:10:00'
) src
LEFT JOIN t_health_report_access_log l
       ON l.report_id = src.report_id
      AND l.action = src.action
      AND l.created_time = src.created_time
WHERE src.report_id IS NOT NULL
  AND l.id IS NULL;

INSERT INTO t_report_interpretation
    (report_id, member_id, manager_name, content, created_time, updated_time)
SELECT @demo_report_202601_id, @demo_member_id, @demo_manager_name,
       '从 1 月复查结果看，血糖已经从明显异常回落到临界范围附近，说明饮食控制和快走执行有效。下一步重点是继续降低 BMI 和总胆固醇，避免节假日反弹。',
       '2026-01-17 10:20:00', '2026-01-17 10:20:00'
FROM dual
WHERE @demo_report_202601_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM t_report_interpretation WHERE report_id = @demo_report_202601_id
);

SET @demo_interpretation_202601_id := (
    SELECT id FROM t_report_interpretation WHERE report_id = @demo_report_202601_id LIMIT 1
);

INSERT INTO t_report_interpretation_reply
    (interpretation_id, sender_role, sender_name, content, created_time)
SELECT src.interpretation_id, src.sender_role, src.sender_name, src.content, src.created_time
FROM (
    SELECT @demo_interpretation_202601_id AS interpretation_id, 'MEMBER' AS sender_role, @demo_member_name AS sender_name,
           '春节期间聚餐比较多，如果体重反弹了，是先控饮食还是先加运动更合适？' AS content,
           '2026-01-17 10:35:00' AS created_time
    UNION ALL
    SELECT @demo_interpretation_202601_id, 'MANAGER', @demo_manager_name,
           '优先把晚餐主食和酒精控制住，再补足每周 4 次中等强度运动，这样更容易把体重反弹控制在 1kg 以内。', '2026-01-17 10:50:00'
) src
LEFT JOIN t_report_interpretation_reply r
       ON r.interpretation_id = src.interpretation_id
      AND r.sender_role = src.sender_role
      AND r.content = src.content
WHERE src.interpretation_id IS NOT NULL
  AND r.id IS NULL;

INSERT INTO t_followup_task
    (member_id, report_id, manager_name, risk_level, due_date, status, goal, created_time, updated_time, done_time, done_note)
SELECT src.member_id, src.report_id, src.manager_name, src.risk_level, src.due_date, src.status, src.goal,
       src.created_time, src.updated_time, src.done_time, src.done_note
FROM (
    SELECT @demo_member_id AS member_id, @demo_report_202511_id AS report_id, @demo_manager_name AS manager_name,
           '高风险' AS risk_level, '2025-12-15' AS due_date, 'DONE' AS status,
           '先完成甜饮替换和每周 3 次快走，目标 4 周减重 1kg' AS goal,
           '2025-11-23 09:30:00' AS created_time, '2025-12-16 18:20:00' AS updated_time,
           '2025-12-16 18:20:00' AS done_time, '已基本完成甜饮替换，体重下降约 0.8kg。' AS done_note
    UNION ALL
    SELECT @demo_member_id, @demo_report_202512_id, @demo_manager_name,
           '中风险', '2026-01-08', 'DONE',
           '连续 3 周完成饮食记录，并将快走频率提升到每周 4 次',
           '2025-12-19 09:10:00', '2026-01-09 19:00:00',
           '2026-01-09 19:00:00', '饮食记录连续完成 19 天，运动频率达标。'
) src
LEFT JOIN t_followup_task t
       ON t.member_id = src.member_id
      AND t.goal = src.goal
WHERE src.member_id IS NOT NULL
  AND t.id IS NULL;

SET @demo_followup_202511_id := (
    SELECT id FROM t_followup_task
    WHERE member_id = @demo_member_id
      AND goal = '先完成甜饮替换和每周 3 次快走，目标 4 周减重 1kg'
    LIMIT 1
);
SET @demo_followup_202512_id := (
    SELECT id FROM t_followup_task
    WHERE member_id = @demo_member_id
      AND goal = '连续 3 周完成饮食记录，并将快走频率提升到每周 4 次'
    LIMIT 1
);

INSERT INTO t_followup_record
    (task_id, member_id, manager_name, record_time, result_score, result_level, note, ai_script, created_time)
SELECT src.task_id, src.member_id, src.manager_name, src.record_time, src.result_score, src.result_level,
       src.note, src.ai_script, src.created_time
FROM (
    SELECT @demo_followup_202511_id AS task_id, @demo_member_id AS member_id, @demo_manager_name AS manager_name,
           '2025-12-16 18:20:00' AS record_time, 68 AS result_score, '一般' AS result_level,
           '甜饮控制已开始见效，但晚餐主食控制仍不稳定，建议继续强化执行。' AS note,
           '先追问过去 7 天甜饮替换执行率，再确认快走频次和晚餐主食控制。' AS ai_script,
           '2025-12-16 18:20:00' AS created_time
    UNION ALL
    SELECT @demo_followup_202512_id, @demo_member_id, @demo_manager_name,
           '2026-01-09 19:00:00', 76, '改善',
           '运动频率已稳定提升，体重继续小幅下降，适合转入维持阶段。 ',
           '确认 3 周饮食记录完成度，再追问运动频次、体重变化和春节期间计划。', '2026-01-09 19:00:00'
) src
LEFT JOIN t_followup_record r
       ON r.task_id = src.task_id
WHERE src.task_id IS NOT NULL
  AND r.id IS NULL;

-- 2) 预约异常场景：取消 / 待审核 / 驳回
INSERT INTO t_order
    (member_id, orderDate, orderType, orderStatus, setmeal_id, address_id, patientName, patientIdCard,
     appointmentSlot, appointmentCode, cancelTime, cancelReason, suggestionStatus, rescheduleCount)
SELECT @demo_member_id, '2026-04-06', '微信预约', '已取消', @demo_setmeal_id, @demo_address_id,
       @demo_member_name, @demo_patient_id_card, '上午 08:00-09:30', 'TJ20260406082C',
       '2026-03-21 09:05:00', '临时出差', 'APPROVED', 0
FROM dual
WHERE @demo_setmeal_id IS NOT NULL
  AND @demo_address_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM t_order WHERE appointmentCode = 'TJ20260406082C'
);

INSERT INTO t_order
    (member_id, orderDate, orderType, orderStatus, setmeal_id, address_id, patientName, patientIdCard,
     appointmentSlot, appointmentCode, suggestionStatus, suggestionAuditBy, suggestionAuditTime, suggestionAuditRemark, rescheduleCount)
SELECT 151, '2026-04-08', '微信预约', '未到诊', @demo_setmeal_id, 13,
       '机构13样本J', '510101196803020105', '上午 08:00-09:30', 'TJ20260408151P',
       'PENDING', NULL, NULL, NULL, 0
FROM dual
WHERE @demo_setmeal_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM t_order WHERE appointmentCode = 'TJ20260408151P'
);

INSERT INTO t_order
    (member_id, orderDate, orderType, orderStatus, setmeal_id, address_id, patientName, patientIdCard,
     appointmentSlot, appointmentCode, cancelTime, cancelReason, suggestionStatus, suggestionAuditBy,
     suggestionAuditTime, suggestionAuditRemark, rescheduleCount)
SELECT 143, '2026-04-09', '微信预约', '已取消', 25, 13,
       '机构13样本B', '510101198805080022', '上午 08:00-09:30', 'TJ20260409143R',
       '2026-03-21 09:18:00', '预约建议未通过', 'REJECTED', '李茂文',
       '2026-03-21 09:18:00', '上午容量已满，建议改约下午时段', 0
FROM dual
WHERE NOT EXISTS (
    SELECT 1 FROM t_order WHERE appointmentCode = 'TJ20260409143R'
);

SET @demo_cancel_order_id := (SELECT id FROM t_order WHERE appointmentCode = 'TJ20260406082C' LIMIT 1);
SET @pending_order_151_id := (SELECT id FROM t_order WHERE appointmentCode = 'TJ20260408151P' LIMIT 1);
SET @rejected_order_143_id := (SELECT id FROM t_order WHERE appointmentCode = 'TJ20260409143R' LIMIT 1);
SET @member150_report_id := (
    SELECT id
    FROM t_health_report
    WHERE member_id = 150
    ORDER BY report_date DESC, id DESC
    LIMIT 1
);

-- 3) 报告/消息时间线 + 已读未读混合态
INSERT INTO t_member_message
    (member_id, category, title, content, link_type, link_id, link_url, is_read, read_time, created_time)
SELECT src.member_id, src.category, src.title, src.content, src.link_type, src.link_id, src.link_url,
       src.is_read, src.read_time, src.created_time
FROM (
    SELECT @demo_member_id AS member_id, 'REPORT' AS category, '2025-11 体检报告已发布' AS title,
           '2025-11 的报告已生成，可查看首次异常指标和趋势基线。' AS content,
           'REPORT_DETAIL' AS link_type, @demo_report_202511_id AS link_id,
           CONCAT('/pages/health_report_detail.html?reportId=', @demo_report_202511_id) AS link_url,
           1 AS is_read, '2025-11-23 09:20:00' AS read_time, '2025-11-22 17:42:00' AS created_time
    UNION ALL
    SELECT @demo_member_id, 'REPORT', '2025-12 复查报告已发布',
           '12 月复查报告已生成，可查看血脂和体重的改善趋势。',
           'REPORT_DETAIL', @demo_report_202512_id,
           CONCAT('/pages/health_report_detail.html?reportId=', @demo_report_202512_id),
           1, '2025-12-19 09:00:00', '2025-12-18 17:46:00'
    UNION ALL
    SELECT @demo_member_id, 'REPORT', '2026-01 复查报告已发布',
           '1 月复查报告已生成，可查看春节前管理效果和健康师解读。',
           'REPORT_DETAIL', @demo_report_202601_id,
           CONCAT('/pages/health_report_detail.html?reportId=', @demo_report_202601_id),
           1, '2026-01-17 20:20:00', '2026-01-16 16:16:00'
    UNION ALL
    SELECT @demo_member_id, 'ORDER', '预约已取消',
           '您 2026-04-06 的预约已取消，原因：临时出差。',
           'ORDER_DETAIL', @demo_cancel_order_id,
           CONCAT('/pages/order_detail.html?orderId=', @demo_cancel_order_id),
           0, NULL, '2026-03-21 09:05:00'
    UNION ALL
    SELECT 151, 'ORDER', '预约建议待审核',
           '您 2026-04-08 的预约建议已提交，正在等待机构审核。',
           'ORDER_DETAIL', @pending_order_151_id,
           CONCAT('/pages/order_detail.html?orderId=', @pending_order_151_id),
           0, NULL, '2026-03-21 09:12:00'
    UNION ALL
    SELECT 143, 'ORDER', '预约建议未通过',
           '您 2026-04-09 的预约建议未通过，建议改约下午时段。',
           'ORDER_DETAIL', @rejected_order_143_id,
           CONCAT('/pages/order_detail.html?orderId=', @rejected_order_143_id),
           0, NULL, '2026-03-21 09:18:00'
) src
LEFT JOIN t_member_message m
       ON m.member_id = src.member_id
      AND m.title = src.title
      AND IFNULL(m.link_id, 0) = IFNULL(src.link_id, 0)
WHERE src.link_id IS NOT NULL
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
           '2025-11 体检报告已发布' AS title, '2025-11 的报告已生成，可查看首次异常指标和趋势基线。' AS content,
           'SUCCESS' AS status, '' AS fail_reason, 0 AS retry_count, NULL AS last_retry_time,
           '2025-11-22 17:42:00' AS created_time, '2025-11-22 17:42:00' AS updated_time
    UNION ALL
    SELECT 'REPORT_READY', 'IN_APP', @demo_member_id, NULL, 'REPORT', 'REPORT_DETAIL', @demo_report_202512_id,
           CONCAT('/pages/health_report_detail.html?reportId=', @demo_report_202512_id),
           '2025-12 复查报告已发布', '12 月复查报告已生成，可查看血脂和体重的改善趋势。',
           'SUCCESS', '', 0, NULL, '2025-12-18 17:46:00', '2025-12-18 17:46:00'
    UNION ALL
    SELECT 'REPORT_READY', 'IN_APP', @demo_member_id, NULL, 'REPORT', 'REPORT_DETAIL', @demo_report_202601_id,
           CONCAT('/pages/health_report_detail.html?reportId=', @demo_report_202601_id),
           '2026-01 复查报告已发布', '1 月复查报告已生成，可查看春节前管理效果和健康师解读。',
           'SUCCESS', '', 0, NULL, '2026-01-16 16:16:00', '2026-01-16 16:16:00'
    UNION ALL
    SELECT 'ORDER_CANCEL', 'IN_APP', @demo_member_id, NULL, 'ORDER', 'ORDER_DETAIL', @demo_cancel_order_id,
           CONCAT('/pages/order_detail.html?orderId=', @demo_cancel_order_id),
           '预约已取消', '您 2026-04-06 的预约已取消，原因：临时出差。',
           'SUCCESS', '', 0, NULL, '2026-03-21 09:05:00', '2026-03-21 09:05:00'
    UNION ALL
    SELECT 'FOLLOWUP_REMINDER_DISABLED', 'EMAIL', 150, 'sample12i@demo.com', 'SYSTEM', NULL, NULL, NULL,
           '阶段随访提醒', '系统检测到模板已停用，本次提醒进入待处理队列。',
           'PENDING', '', 0, NULL, '2026-03-21 10:20:00', '2026-03-21 10:20:00'
) src
LEFT JOIN t_message_send_log l
       ON l.template_code = src.template_code
      AND IFNULL(l.member_id, 0) = IFNULL(src.member_id, 0)
      AND l.channel = src.channel
      AND l.title = src.title
WHERE src.member_id IS NOT NULL
  AND l.id IS NULL;

-- 4) 咨询中心：新增紧急会话和未读回复
INSERT INTO t_consult_session
    (member_id, manager_name, status, priority, ticket_no, created_time, last_msg_time, last_reply_time)
SELECT @demo_member_id, @demo_manager_name, 'OPEN', 'URGENT', 'CS202603210082U',
       '2026-03-21 09:20:00', '2026-03-21 09:45:00', '2026-03-21 09:45:00'
FROM dual
WHERE NOT EXISTS (
    SELECT 1 FROM t_consult_session WHERE ticket_no = 'CS202603210082U'
);

SET @consult_urgent_demo_id := (SELECT id FROM t_consult_session WHERE ticket_no = 'CS202603210082U' LIMIT 1);

INSERT INTO t_consult_message
    (session_id, sender_role, sender_id, sender_name, content, is_read, created_time)
SELECT src.session_id, src.sender_role, src.sender_id, src.sender_name, src.content, src.is_read, src.created_time
FROM (
    SELECT @consult_urgent_demo_id AS session_id, 'MEMBER' AS sender_role, @demo_member_id AS sender_id,
           @demo_member_name AS sender_name,
           '父亲这周连续两天晨起血压偏高，需不需要提前复查或调整到院时间？' AS content,
           1 AS is_read, '2026-03-21 09:20:00' AS created_time
    UNION ALL
    SELECT @consult_urgent_demo_id, 'MANAGER', NULL, @demo_manager_name,
           '建议先连续 3 天记录晨晚血压，如收缩压持续 ≥ 140mmHg，请优先预约上午门诊复查并携带近期记录。', 0, '2026-03-21 09:45:00'
) src
LEFT JOIN t_consult_message m
       ON m.session_id = src.session_id
      AND m.sender_role = src.sender_role
      AND m.content = src.content
WHERE src.session_id IS NOT NULL
  AND m.id IS NULL;

INSERT INTO t_member_message
    (member_id, category, title, content, link_type, link_id, link_url, is_read, read_time, created_time)
SELECT @demo_member_id, 'CONSULT', '紧急咨询已有回复',
       '关于“父亲血压偏高”的紧急咨询已收到健康管理师回复，请尽快查看。',
       'CONSULT_CENTER', @consult_urgent_demo_id, '/pages/consult_center.html', 0, NULL, '2026-03-21 09:46:00'
FROM dual
WHERE @consult_urgent_demo_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM t_member_message
    WHERE member_id = @demo_member_id
      AND title = '紧急咨询已有回复'
      AND link_id = @consult_urgent_demo_id
);

-- 5) 模板与资源的异常态：停用模板 / 停用医生
INSERT INTO t_message_template
    (code, name, category, channel, sms_template_code, title_tpl, content_tpl, enabled, created_time, updated_time)
VALUES
    ('FOLLOWUP_REMINDER_DISABLED', '阶段随访提醒（停用）', 'SYSTEM', 'EMAIL', 'SMS_FOLLOWUP_REMINDER', '阶段随访提醒',
     '您有一条新的阶段随访提醒，请尽快查看。', 0, NOW(), NOW())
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
    ('AI_HEALTH_CHAT_LEGACY', '旧版健康问答模板', 'HEALTH_CHAT',
     '你是历史版本 AI 助手，仅作为保留模板，不参与当前联调。', '问题：${question}', 0, NOW(), NOW())
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    scene = VALUES(scene),
    system_tpl = VALUES(system_tpl),
    user_tpl = VALUES(user_tpl),
    enabled = VALUES(enabled),
    updated_time = NOW();

SET @dept_manage_id := (SELECT id FROM t_department WHERE name = '健康管理门诊' LIMIT 1);

INSERT INTO t_doctor (department_id, name, title, phone, status, created_time, updated_time)
SELECT @dept_manage_id, '高敏', '主治医师', '028-85501241', 'INACTIVE', NOW(), NOW()
FROM dual
WHERE @dept_manage_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM t_doctor WHERE department_id = @dept_manage_id AND name = '高敏'
);

-- 6) 干预计划异常态：成员 150 已达标关闭
INSERT INTO t_intervention_plan
    (member_id, food_plan, sport_plan, comment, updated_by, updated_time, status, goal_achieved, achieved_note, close_reason, close_by, close_time)
SELECT 150,
       '维持清淡饮食，减少应酬晚餐，周中至少 4 天控制主食摄入。 ',
       '每周 4 次 40 分钟快走，外加 1 次拉伸放松，进入维持期。',
       '阶段性目标已完成，后续转入季度复查节奏。',
       @member150_manager_name, '2026-03-20 18:20:00', 'CLOSED', 1,
       'BMI 和血压已回到目标区间，可转入维持观察。', '阶段性目标达成',
       @member150_manager_name, '2026-03-20 18:20:00'
FROM dual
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
           '维持清淡饮食，减少应酬晚餐，周中至少 4 天控制主食摄入。' AS food_plan,
           '每周 4 次 40 分钟快走，外加 1 次拉伸放松，进入维持期。' AS sport_plan,
           '复查结果达标，转入维持阶段。' AS comment,
           @member150_manager_name AS updated_by, '2026-03-20 18:20:00' AS updated_time,
           '阶段目标达成后关闭计划' AS change_reason, 'CLOSED' AS status, 1 AS goal_achieved,
           'BMI 和血压已回到目标区间，可转入季度复查。' AS achieved_note,
           '阶段性目标达成' AS close_reason, @member150_manager_name AS close_by, '2026-03-20 18:20:00' AS close_time
) src
LEFT JOIN t_intervention_plan_record r
       ON r.member_id = src.member_id
      AND r.version_no = src.version_no
WHERE r.id IS NULL;

SET @member150_plan_record_v2_id := (
    SELECT id FROM t_intervention_plan_record WHERE member_id = 150 AND version_no = 2 LIMIT 1
);

INSERT INTO t_intervention_feedback
    (record_id, member_id, confirm_status, feedback_text, feedback_time)
SELECT @member150_plan_record_v2_id, 150, '已确认',
       '当前体重和睡眠都维持稳定，希望后续改为季度提醒。', '2026-03-20 19:00:00'
FROM dual
WHERE @member150_plan_record_v2_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM t_intervention_feedback WHERE record_id = @member150_plan_record_v2_id AND member_id = 150
);

INSERT INTO t_followup_task
    (member_id, report_id, manager_name, risk_level, due_date, status, goal, created_time, updated_time, done_time, done_note)
SELECT 150, @member150_report_id, @member150_manager_name, '中风险', '2026-03-20', 'CLOSED',
       '完成阶段性血压和作息调整，转入季度复查', '2026-03-14 09:00:00', '2026-03-20 18:20:00',
       NULL, '阶段目标已达成，后续改为季度复查提醒。'
FROM dual
WHERE @member150_report_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM t_followup_task
    WHERE member_id = 150
      AND goal = '完成阶段性血压和作息调整，转入季度复查'
);

-- 7) 评价补齐：订单、咨询各至少一条，便于满意度统计和筛选
INSERT INTO t_member_feedback
    (member_id, biz_type, biz_id, score, comment, created_time, updated_time)
SELECT @demo_member_id, 'ORDER', @demo_order_202602_id, 5,
       '预约过程清晰，改期和取消说明都比较直观。', '2026-03-21 10:05:00', '2026-03-21 10:05:00'
FROM dual
WHERE @demo_order_202602_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM t_member_feedback
    WHERE member_id = @demo_member_id
      AND biz_type = 'ORDER'
      AND biz_id = @demo_order_202602_id
);

INSERT INTO t_member_feedback
    (member_id, biz_type, biz_id, score, comment, created_time, updated_time)
SELECT @demo_member_id, 'CONSULT', @consult_urgent_demo_id, 4,
       '咨询回复比较及时，建议后续补一个血压记录模板会更方便。', '2026-03-21 10:10:00', '2026-03-21 10:10:00'
FROM dual
WHERE @consult_urgent_demo_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM t_member_feedback
    WHERE member_id = @demo_member_id
      AND biz_type = 'CONSULT'
      AND biz_id = @consult_urgent_demo_id
);
