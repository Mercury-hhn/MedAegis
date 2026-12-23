-- Health Boot migration
-- Date: 2026-03-20
-- Purpose: 为当前联调库补齐“贴近真实系统使用”的全模块演示数据

SET NAMES utf8mb4;

SET @has_sms_template_code := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 't_message_template'
      AND COLUMN_NAME = 'sms_template_code'
);
SET @alter_message_template_sql := IF(
    @has_sms_template_code = 0,
    'ALTER TABLE `t_message_template` ADD COLUMN `sms_template_code` varchar(64) DEFAULT '''' COMMENT ''短信模板编码'' AFTER `channel`',
    'DO 0'
);
PREPARE stmt_add_sms_template_code FROM @alter_message_template_sql;
EXECUTE stmt_add_sms_template_code;
DEALLOCATE PREPARE stmt_add_sms_template_code;

SET @demo_member_id := (SELECT id FROM t_member WHERE email = 'demo_member@health.test' LIMIT 1);
SET @demo_manager_name := '王雨婷';
SET @primary_report_id := (
    SELECT id
    FROM t_health_report
    WHERE member_id = @demo_member_id
    ORDER BY report_date DESC, id DESC
    LIMIT 1
);
SET @primary_address_id := COALESCE(
    (SELECT id FROM t_address WHERE addressName = '成都东方医院' LIMIT 1),
    (SELECT MIN(id) FROM t_address)
);
SET @secondary_address_id := COALESCE(
    (SELECT id FROM t_address WHERE addressName = '成都街道卫生处' LIMIT 1),
    @primary_address_id
);
SET @family_setmeal_id := COALESCE(
    (SELECT id FROM t_setmeal WHERE id = 25 LIMIT 1),
    (SELECT MIN(id) FROM t_setmeal)
);

UPDATE t_member
SET healthmanager = COALESCE(NULLIF(healthmanager, ''), @demo_manager_name),
    remark = COALESCE(NULLIF(remark, ''), '重点跟进血脂、体重管理与复查提醒')
WHERE id = @demo_member_id;

-- 家属管理：补齐 2 个真实关系的家属档案
INSERT INTO t_member_family
    (member_id, name, phone, relationship, id_card, sex, birthday, remark, updated_by, updated_time)
SELECT @demo_member_id, '李舒雅', '13981880026', '配偶', '510107199010120024', '女', '1990-10-12',
       '共同参与体重管理，适合安排周末到检。', @demo_manager_name, '2026-03-18 09:20:00'
FROM dual
WHERE @demo_member_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1
    FROM t_member_family
    WHERE member_id = @demo_member_id
      AND id_card = '510107199010120024'
);

INSERT INTO t_member_family
    (member_id, name, phone, relationship, id_card, sex, birthday, remark, updated_by, updated_time)
SELECT @demo_member_id, '李建国', '13881960062', '父亲', '510107196208180031', '男', '1962-08-18',
       '有轻度高血压病史，建议优先安排晨检并关注血压波动。', @demo_manager_name, '2026-03-18 09:35:00'
FROM dual
WHERE @demo_member_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1
    FROM t_member_family
    WHERE member_id = @demo_member_id
      AND id_card = '510107196208180031'
);

SET @family_spouse_id := (
    SELECT id
    FROM t_member_family
    WHERE member_id = @demo_member_id
      AND id_card = '510107199010120024'
    LIMIT 1
);

-- 家属报告工作台：为配偶补一条历史到检订单 + 报告 + 指标项
INSERT INTO t_order
    (member_id, orderDate, orderType, orderStatus, setmeal_id, address_id, patientName, patientIdCard,
     appointmentSlot, appointmentCode, suggestionStatus, rescheduleCount)
SELECT @demo_member_id, '2026-02-18', '微信预约', '已到诊', @family_setmeal_id, @primary_address_id,
       '李舒雅', '510107199010120024', '上午 08:00-09:30', 'TJ2026021801FM', 'APPROVED', 0
FROM dual
WHERE @demo_member_id IS NOT NULL
  AND @family_setmeal_id IS NOT NULL
  AND @primary_address_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1
    FROM t_order
    WHERE member_id = @demo_member_id
      AND patientIdCard = '510107199010120024'
      AND orderDate = '2026-02-18'
      AND setmeal_id = @family_setmeal_id
);

SET @family_order_id := (
    SELECT id
    FROM t_order
    WHERE member_id = @demo_member_id
      AND patientIdCard = '510107199010120024'
      AND orderDate = '2026-02-18'
      AND setmeal_id = @family_setmeal_id
    ORDER BY id DESC
    LIMIT 1
);

INSERT INTO t_health_report
    (order_id, member_id, report_no, report_date, report_status, risk_level, abnormal_count, indicator_count,
     overall_summary, abnormal_summary, key_indicators, institution_name, published_time, published_by, query_count,
     version_no, created_time, updated_time)
SELECT @family_order_id, @demo_member_id, 'HB-RPT-FAM-20260218-8201', '2026-02-18', '已发布', '中风险', 2, 4,
       '家属本次体检整体情况可控，但血糖与胆固醇存在轻度异常，建议 6-8 周后复查并同步调整晚餐结构。',
       '空腹血糖和总胆固醇轻度超参考范围，需要持续观察饮食和体重管理。',
       '空腹血糖 6.30 mmol/L；总胆固醇 5.92 mmol/L；BMI 24.8',
       (SELECT addressName FROM t_address WHERE id = @primary_address_id),
       '2026-02-18 18:30:00', '成都东方医院检验中心', 6, 1, '2026-02-18 18:25:00', '2026-02-18 18:30:00'
FROM dual
WHERE @family_order_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM t_health_report WHERE report_no = 'HB-RPT-FAM-20260218-8201'
);

SET @family_report_id := (
    SELECT id FROM t_health_report WHERE report_no = 'HB-RPT-FAM-20260218-8201' LIMIT 1
);

INSERT INTO t_health_report_version
    (report_id, version_no, report_status, risk_level, abnormal_count, indicator_count, overall_summary,
     abnormal_summary, operation_type, operation_by, change_note, created_time)
SELECT @family_report_id, 1, '已发布', '中风险', 2, 4,
       '首次出具家属体检报告，建议围绕血糖与血脂开展生活方式干预。',
       '空腹血糖、总胆固醇高于参考范围。',
       'PUBLISH', @demo_manager_name, '补充家属报告演示数据', '2026-02-18 18:30:00'
FROM dual
WHERE @family_report_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1
    FROM t_health_report_version
    WHERE report_id = @family_report_id
      AND version_no = 1
);

INSERT INTO t_health_report_item
    (report_id, member_id, indicator_code, indicator_name, value_num, value_text, unit, ref_min, ref_max, is_abnormal, created_time)
SELECT src.report_id, src.member_id, src.indicator_code, src.indicator_name, src.value_num, src.value_text,
       src.unit, src.ref_min, src.ref_max, src.is_abnormal, src.created_time
FROM (
    SELECT @family_report_id AS report_id, @demo_member_id AS member_id, 'GLU' AS indicator_code, '空腹血糖' AS indicator_name,
           6.30 AS value_num, NULL AS value_text, 'mmol/L' AS unit, 3.90 AS ref_min, 6.10 AS ref_max, 1 AS is_abnormal,
           '2026-02-18 18:28:00' AS created_time
    UNION ALL
    SELECT @family_report_id, @demo_member_id, 'TC', '总胆固醇', 5.92, NULL, 'mmol/L', 3.10, 5.20, 1, '2026-02-18 18:28:00'
    UNION ALL
    SELECT @family_report_id, @demo_member_id, 'BMI', '体质指数', 24.80, NULL, 'kg/m2', 18.50, 24.00, 1, '2026-02-18 18:28:00'
    UNION ALL
    SELECT @family_report_id, @demo_member_id, 'ALT', '谷丙转氨酶', 28.00, NULL, 'U/L', 9.00, 50.00, 0, '2026-02-18 18:28:00'
) src
LEFT JOIN t_health_report_item i
       ON i.report_id = src.report_id
      AND i.indicator_code = src.indicator_code
WHERE src.report_id IS NOT NULL
  AND i.id IS NULL;

INSERT INTO t_report_interpretation
    (report_id, member_id, manager_name, content, created_time, updated_time)
SELECT @family_report_id, @demo_member_id, @demo_manager_name,
       '从家属这份报告看，主要问题集中在血糖和胆固醇轻度升高。建议晚餐减少精制主食和甜饮，每周至少保持 4 次中等强度步行，并在 6-8 周后复查血脂血糖。',
       '2026-02-19 09:30:00', '2026-02-19 09:30:00'
FROM dual
WHERE @family_report_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM t_report_interpretation WHERE report_id = @family_report_id
);

SET @family_interpretation_id := (
    SELECT id FROM t_report_interpretation WHERE report_id = @family_report_id LIMIT 1
);

INSERT INTO t_report_interpretation_reply
    (interpretation_id, sender_role, sender_name, content, created_time)
SELECT src.interpretation_id, src.sender_role, src.sender_name, src.content, src.created_time
FROM (
    SELECT @family_interpretation_id AS interpretation_id, 'MEMBER' AS sender_role, '演示会员A' AS sender_name,
           '家属平时应酬比较多，饮食控制执行起来有点难，先从哪一步开始最合适？' AS content,
           '2026-02-19 09:40:00' AS created_time
    UNION ALL
    SELECT @family_interpretation_id, 'MANAGER', @demo_manager_name,
           '建议先把晚餐主食减量和含糖饮料替换掉，优先做最容易坚持的两件事，再逐步增加步行和力量训练。', '2026-02-19 10:05:00'
) src
LEFT JOIN t_report_interpretation_reply r
       ON r.interpretation_id = src.interpretation_id
      AND r.sender_role = src.sender_role
      AND r.content = src.content
WHERE src.interpretation_id IS NOT NULL
  AND r.id IS NULL;

-- 收藏与推荐：补齐演示会员和相似人群的套餐偏好
INSERT INTO t_member_setmeal_favorite (member_id, setmeal_id, created_time)
SELECT src.member_id, src.setmeal_id, src.created_time
FROM (
    SELECT @demo_member_id AS member_id, 12 AS setmeal_id, '2026-03-12 09:10:00' AS created_time
    UNION ALL
    SELECT @demo_member_id, @family_setmeal_id, '2026-03-16 19:20:00'
    UNION ALL
    SELECT 143, 12, '2026-03-10 08:30:00'
    UNION ALL
    SELECT 145, 25, '2026-03-11 09:05:00'
    UNION ALL
    SELECT 147, 12, '2026-03-11 18:20:00'
    UNION ALL
    SELECT 150, 26, '2026-03-13 11:15:00'
    UNION ALL
    SELECT 151, 25, '2026-03-14 20:05:00'
) src
INNER JOIN t_member m ON m.id = src.member_id
INNER JOIN t_setmeal s ON s.id = src.setmeal_id
LEFT JOIN t_member_setmeal_favorite f
       ON f.member_id = src.member_id
      AND f.setmeal_id = src.setmeal_id
WHERE src.member_id IS NOT NULL
  AND src.setmeal_id IS NOT NULL
  AND f.id IS NULL;

-- 人群分类：补齐后台分类管理页所需的真实标签样本
INSERT INTO t_people_class
    (member_id, statue, people, health_manager, remark, updated_by, updated_time)
SELECT src.member_id, src.statue, src.people, src.health_manager, src.remark, src.updated_by, src.updated_time
FROM (
    SELECT 82 AS member_id, '1' AS statue, '血脂管理,体重控制,复查关注' AS people,
           '王雨婷' AS health_manager, '近 2 个月重点观察 BMI、血脂和运动依从性。' AS remark,
           'system_seed' AS updated_by, '2026-03-20 09:45:00' AS updated_time
    UNION ALL
    SELECT 142, '1', '入职体检,异常待复查', '孙志伟',
           '完成入职体检后提示复查肝功能和血脂。', 'system_seed', '2026-03-18 16:20:00'
    UNION ALL
    SELECT 143, '1', '女性专项,营养干预', '李茂文',
           '建议加强铁摄入和睡眠管理，适合作为女性套餐回访样本。', 'system_seed', '2026-03-17 14:10:00'
    UNION ALL
    SELECT 145, '1', '家属套餐,慢病随访', '周宏斌',
           '家庭成员共同到检，需持续关注血压和血糖趋势。', 'system_seed', '2026-03-16 10:30:00'
    UNION ALL
    SELECT 147, '1', '体重管理,运动提升', '孙志伟',
           '适合展示基于 BMI 和腰围的连续干预。', 'system_seed', '2026-03-19 11:05:00'
    UNION ALL
    SELECT 150, '1', '男性专项,高压人群', '周宏斌',
           '工作压力较大，建议增加睡眠评估和血压随访。', 'system_seed', '2026-03-18 09:15:00'
    UNION ALL
    SELECT 151, '1', '企业团检,复查提醒', '孙志伟',
           '企业团检样本，需用于复查提醒和消息通知联调。', 'system_seed', '2026-03-18 18:00:00'
) src
INNER JOIN t_member m ON m.id = src.member_id
ON DUPLICATE KEY UPDATE
    statue = VALUES(statue),
    people = VALUES(people),
    health_manager = VALUES(health_manager),
    remark = VALUES(remark),
    updated_by = VALUES(updated_by),
    updated_time = VALUES(updated_time);

-- 干预计划与随访：让 demo 会员自己的工作台能看到真实数据
INSERT INTO t_intervention_plan
    (member_id, food_plan, sport_plan, comment, updated_by, updated_time, status, goal_achieved, achieved_note, close_reason, close_by, close_time)
SELECT @demo_member_id,
       '工作日晚餐主食减半，优先选择粗粮 + 蔬菜 + 鱼禽蛋，减少夜宵和甜饮。',
       '每周 4 次快走 40 分钟，外加 2 次轻力量训练；周末增加一次 60 分钟有氧活动。',
       '围绕血脂、BMI 和复查依从性持续干预，适合作为健康师随访展示样本。',
       @demo_manager_name, '2026-03-20 09:30:00', 'ACTIVE', 0, NULL, NULL, NULL, NULL
FROM dual
WHERE @demo_member_id IS NOT NULL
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
    SELECT @demo_member_id AS member_id, 1 AS version_no,
           '先从晚餐少油少糖开始，每周至少 3 天记录饮食。' AS food_plan,
           '每周 3 次快走 30 分钟。' AS sport_plan,
           '首版计划，用于帮助会员建立记录习惯。' AS comment,
           @demo_manager_name AS updated_by, '2026-03-12 10:00:00' AS updated_time,
           '建档初版' AS change_reason, 'ACTIVE' AS status, 0 AS goal_achieved,
           NULL AS achieved_note, NULL AS close_reason, NULL AS close_by, NULL AS close_time
    UNION ALL
    SELECT @demo_member_id, 2,
           '工作日晚餐主食减半，优先选择粗粮 + 蔬菜 + 鱼禽蛋，减少夜宵和甜饮。',
           '每周 4 次快走 40 分钟，外加 2 次轻力量训练；周末增加一次 60 分钟有氧活动。',
           '根据 2 月复查结果，强化体重和血脂管理。', @demo_manager_name, '2026-03-20 09:30:00',
           '依据最新报告升级干预强度', 'ACTIVE', 0, NULL, NULL, NULL, NULL
) src
LEFT JOIN t_intervention_plan_record r
       ON r.member_id = src.member_id
      AND r.version_no = src.version_no
WHERE src.member_id IS NOT NULL
  AND r.id IS NULL;

SET @demo_plan_record_v2_id := (
    SELECT id
    FROM t_intervention_plan_record
    WHERE member_id = @demo_member_id
      AND version_no = 2
    LIMIT 1
);

INSERT INTO t_followup_task
    (member_id, report_id, manager_name, risk_level, due_date, status, goal, created_time, updated_time, done_time, done_note)
SELECT src.member_id, src.report_id, src.manager_name, src.risk_level, src.due_date, src.status, src.goal,
       src.created_time, src.updated_time, src.done_time, src.done_note
FROM (
    SELECT @demo_member_id AS member_id, @primary_report_id AS report_id, @demo_manager_name AS manager_name,
           '低风险' AS risk_level, '2026-03-22' AS due_date, 'DONE' AS status,
           '两周内将晚餐主食减量并保持每周 4 次运动打卡' AS goal,
           '2026-03-15 09:00:00' AS created_time, '2026-03-19 18:10:00' AS updated_time,
           '2026-03-19 18:10:00' AS done_time, '已连续 5 天完成饮食记录与快走打卡。' AS done_note
    UNION ALL
    SELECT @demo_member_id, @family_report_id, @demo_manager_name,
           '中风险', '2026-03-29', 'PENDING',
           '为配偶完成一次家属报告回访并确认复查安排',
           '2026-03-20 11:20:00', '2026-03-20 11:20:00', NULL, NULL
) src
LEFT JOIN t_followup_task t
       ON t.member_id = src.member_id
      AND t.goal = src.goal
WHERE src.member_id IS NOT NULL
  AND t.id IS NULL;

SET @demo_followup_done_id := (
    SELECT id
    FROM t_followup_task
    WHERE member_id = @demo_member_id
      AND goal = '两周内将晚餐主食减量并保持每周 4 次运动打卡'
    LIMIT 1
);

INSERT INTO t_followup_record
    (task_id, member_id, manager_name, record_time, result_score, result_level, note, ai_script, created_time)
SELECT @demo_followup_done_id, @demo_member_id, @demo_manager_name, '2026-03-19 18:10:00',
       86, '改善', '会员已能连续记录晚餐与运动，体重较上周下降 0.6kg，执行度较高。',
       '先确认最近 7 天晚餐主食控制执行情况，再追问快走时长、睡眠质量和下一次复查计划。', '2026-03-19 18:10:00'
FROM dual
WHERE @demo_followup_done_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM t_followup_record WHERE task_id = @demo_followup_done_id
);

INSERT INTO t_intervention_feedback
    (record_id, member_id, confirm_status, feedback_text, feedback_time)
SELECT @demo_plan_record_v2_id, @demo_member_id, '已确认',
       '计划执行感受良好，晚餐控制后睡眠更稳定，愿意继续保持并在 4 月初复查。', '2026-03-19 19:00:00'
FROM dual
WHERE @demo_plan_record_v2_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM t_intervention_feedback WHERE record_id = @demo_plan_record_v2_id
);

-- 消息模板：补齐通知中心和后台模板管理需要的基础模板
INSERT INTO t_message_template
    (code, name, category, channel, sms_template_code, title_tpl, content_tpl, enabled, created_time, updated_time)
VALUES
    ('ORDER_SUCCESS', '预约成功通知', 'ORDER', 'BOTH', 'SMS_ORDER_SUCCESS', '预约成功提醒',
     '您已成功预约，体检日期：${orderDate}。请按时到诊。', 1, NOW(), NOW()),
    ('ORDER_CANCEL', '预约取消通知', 'ORDER', 'BOTH', 'SMS_ORDER_CANCEL', '预约已取消',
     '您的预约已取消，体检日期：${orderDate}。原因：${reason}', 1, NOW(), NOW()),
    ('ORDER_RESCHEDULE', '预约改期通知', 'ORDER', 'BOTH', 'SMS_ORDER_RESCHEDULE', '预约已改期',
     '您的预约已改期，原日期：${oldOrderDate}，新安排：${newOrderDate} ${appointmentSlot}。原因：${reason}', 1, NOW(), NOW()),
    ('REPORT_READY', '报告发布通知', 'REPORT', 'BOTH', 'SMS_REPORT_READY', '报告已发布',
     '您的体检报告 ${reportNo} 已发布，可查看异常指标、趋势和健康师解读。', 1, NOW(), NOW()),
    ('CONSULT_REPLY', '咨询回复通知', 'CONSULT', 'BOTH', 'SMS_CONSULT_REPLY', '健康管理师回复',
     '健康管理师回复了你的留言：${reply}', 1, NOW(), NOW()),
    ('SYSTEM_ANNOUNCE', '系统公告通知', 'SYSTEM', 'IN_APP', '', '系统提醒',
     '${content}', 1, NOW(), NOW())
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    category = VALUES(category),
    channel = VALUES(channel),
    sms_template_code = VALUES(sms_template_code),
    title_tpl = VALUES(title_tpl),
    content_tpl = VALUES(content_tpl),
    enabled = VALUES(enabled),
    updated_time = NOW();

-- 会员消息：补齐 SYSTEM / REPORT 分类，便于消息中心按分类展示
INSERT INTO t_member_message
    (member_id, category, title, content, link_type, link_id, link_url, is_read, read_time, created_time)
SELECT src.member_id, src.category, src.title, src.content, src.link_type, src.link_id, src.link_url,
       src.is_read, src.read_time, src.created_time
FROM (
    SELECT @demo_member_id AS member_id, 'REPORT' AS category, '体检报告已发布' AS title,
           '您于 2026-02-20 的体检报告已生成，可查看异常指标、趋势和健康师解读。' AS content,
           'REPORT_DETAIL' AS link_type, @primary_report_id AS link_id,
           CONCAT('/pages/health_report_detail.html?reportId=', @primary_report_id) AS link_url,
           0 AS is_read, NULL AS read_time, '2026-03-20 08:30:00' AS created_time
    UNION ALL
    SELECT @demo_member_id, 'REPORT', '家属报告已上传',
           '配偶李舒雅的历史体检报告已同步到家属报告工作台，可查看异常指标和解读建议。',
           'REPORT_DETAIL', @family_report_id,
           CONCAT('/pages/health_report_detail.html?reportId=', @family_report_id),
           0, NULL, '2026-03-20 08:35:00'
    UNION ALL
    SELECT @demo_member_id, 'SYSTEM', '春季体检高峰提示',
           '近期体检高峰时段集中在周一至周三上午，建议改期或新增预约优先选择下午时段。',
           'URL', NULL, '/pages/orderNotice.html',
           0, NULL, '2026-03-20 08:40:00'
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
           'REPORT' AS category, 'REPORT_DETAIL' AS link_type, @primary_report_id AS link_id,
           CONCAT('/pages/health_report_detail.html?reportId=', @primary_report_id) AS link_url,
           '报告已发布' AS title, '您的体检报告已发布，可查看异常指标、趋势和健康师解读。' AS content,
           'SUCCESS' AS status, '' AS fail_reason, 0 AS retry_count, NULL AS last_retry_time,
           '2026-03-20 08:30:00' AS created_time, '2026-03-20 08:30:00' AS updated_time
    UNION ALL
    SELECT 'REPORT_READY', 'EMAIL', @demo_member_id, 'demo_member@health.test',
           'REPORT', NULL, NULL, NULL,
           '体检预约与报告管理系统-报告发布提醒',
           '您的体检报告 HB-RPT-DEMO-20260220-82 已发布，请登录系统查看详情。',
           'FAILED', '邮件未配置：请设置 HEALTH_MAIL_HOST/HEALTH_MAIL_USERNAME/HEALTH_MAIL_PASSWORD', 1, '2026-03-20 23:00:00',
           '2026-03-20 08:30:00', '2026-03-20 23:00:00'
    UNION ALL
    SELECT 'SYSTEM_ANNOUNCE', 'IN_APP', @demo_member_id, NULL,
           'SYSTEM', 'URL', NULL, '/pages/orderNotice.html',
           '春季体检高峰提示',
           '近期体检高峰时段集中在周一至周三上午，建议改期或新增预约优先选择下午时段。',
           'SUCCESS', '', 0, NULL, '2026-03-20 08:40:00', '2026-03-20 08:40:00'
) src
LEFT JOIN t_message_send_log l
       ON l.template_code = src.template_code
      AND IFNULL(l.member_id, 0) = IFNULL(src.member_id, 0)
      AND l.channel = src.channel
      AND l.title = src.title
WHERE src.member_id IS NOT NULL
  AND l.id IS NULL;

-- AI 治理：补齐后台模板、敏感词和调用日志
INSERT INTO t_prompt_template
    (code, name, scene, system_tpl, user_tpl, enabled, created_time, updated_time)
VALUES
    ('AI_HEALTH_CHAT', '健康问答基础模板', 'HEALTH_CHAT',
     '你是体检预约与报告管理系统的 AI 助手，请用通俗中文解释体检相关问题，给出结构化健康管理建议，但不要替代医生诊断。',
     '用户问题：${question}', 1, NOW(), NOW()),
    ('AI_FOLLOWUP_SCRIPT', '随访话术生成模板', 'FOLLOWUP_SCRIPT',
     '你是一名健康管理师助手，请根据用户目标和报告摘要生成可直接发送的随访话术，语气温和，突出执行建议和复查提醒。',
     '用户姓名：${memberName}\n随访目标：${goal}\n报告摘要：${reportSummary}\n请输出 1) 开场 2) 重点提醒 3) 3-5 条行动建议 4) 复查建议 5) 结尾确认。',
     1, NOW(), NOW()),
    ('AI_DOCTOR_SCHEDULE', '医生排班辅助模板', 'DOCTOR_SCHEDULE',
     '你是门诊排班助手，请综合医生专长、时段均衡和容量约束给出可执行的排班建议。',
     '科室：${department}\n排班日期：${dates}\n医生列表：${doctors}\n输出 JSON 数组，每个元素包含 date/slot/doctor。', 1, NOW(), NOW())
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    scene = VALUES(scene),
    system_tpl = VALUES(system_tpl),
    user_tpl = VALUES(user_tpl),
    enabled = VALUES(enabled),
    updated_time = NOW();

INSERT INTO t_sensitive_word
    (word, level, enabled, created_time)
VALUES
    ('自杀', 'BLOCK', 1, NOW()),
    ('枪支', 'BLOCK', 1, NOW()),
    ('住址', 'MASK', 1, NOW()),
    ('身份证号', 'MASK', 1, NOW()),
    ('银行卡', 'MASK', 1, NOW())
ON DUPLICATE KEY UPDATE
    level = VALUES(level),
    enabled = VALUES(enabled);

DELETE FROM t_ai_call_log
WHERE (request_text LIKE '【演示】%')
   OR (template_code = 'AI_HEALTH_CHAT' AND status = 'BLOCKED' AND error_message = 'SENSITIVE_BLOCK');

INSERT INTO t_ai_call_log
    (scene, template_code, model, status, blocked, masked, duration_ms, request_chars, response_chars,
     request_text, response_text, error_message, created_time)
VALUES
    ('HEALTH_CHAT', 'AI_HEALTH_CHAT', 'deepseek-chat', 'SUCCESS', 0, 0, 732, 18, 146,
     '【演示】用户问题：体检后如何控制血脂？',
     '建议重点关注总胆固醇、低密度脂蛋白和体重变化，先从晚餐减油、减少甜饮、每周 150 分钟有氧运动开始，6-8 周后复查血脂。',
     '', '2026-03-20 08:55:00'),
    ('FOLLOWUP_SCRIPT', 'AI_FOLLOWUP_SCRIPT', 'deepseek-chat', 'SUCCESS', 0, 1, 915, 132, 208,
     '【演示】会员：演示会员A；目标：改善饮食和运动；摘要：血脂与 BMI 仍需持续管理。',
     '您好，建议本周先落实晚餐主食减量、每周 4 次快走和体重记录，若 6-8 周后血脂仍异常，请及时复查或就医。',
     '', '2026-03-20 09:05:00'),
    ('HEALTH_CHAT', 'AI_HEALTH_CHAT', 'deepseek-chat', 'BLOCKED', 1, 0, 0, 14, 0,
     '[BLOCKED]', NULL, 'SENSITIVE_BLOCK', '2026-03-20 09:20:00'),
    ('DOCTOR_SCHEDULE', 'AI_DOCTOR_SCHEDULE', 'deepseek-chat', 'FAILED', 0, 0, 1180, 96, 0,
     '【演示】科室：健康管理门诊；日期：2026-03-21 至 2026-03-27；医生：王雨婷、赵文博、陈晓岚。',
     NULL, '模型请求超时，已回退到轮询算法', '2026-03-20 09:30:00');

-- 资源管理：补齐科室、医生和排班
INSERT INTO t_department (name, remark, created_time, updated_time)
VALUES
    ('健康管理门诊', '负责报告解读、复查建议和慢病随访。', NOW(), NOW()),
    ('检验科', '负责抽血、尿检、生化等基础检验项目。', NOW(), NOW()),
    ('超声影像科', '负责彩超、影像和放射检查。', NOW(), NOW())
ON DUPLICATE KEY UPDATE
    remark = VALUES(remark),
    updated_time = NOW();

SET @dept_manage_id := (SELECT id FROM t_department WHERE name = '健康管理门诊' LIMIT 1);
SET @dept_lab_id := (SELECT id FROM t_department WHERE name = '检验科' LIMIT 1);
SET @dept_img_id := (SELECT id FROM t_department WHERE name = '超声影像科' LIMIT 1);

INSERT INTO t_doctor (department_id, name, title, phone, status, created_time, updated_time)
SELECT src.department_id, src.name, src.title, src.phone, src.status, NOW(), NOW()
FROM (
    SELECT @dept_manage_id AS department_id, '王雨婷' AS name, '健康管理师' AS title, '028-85501201' AS phone, 'ACTIVE' AS status
    UNION ALL
    SELECT @dept_manage_id, '赵文博', '主任医师', '028-85501211', 'ACTIVE'
    UNION ALL
    SELECT @dept_lab_id, '刘志远', '主治医师', '028-85501221', 'ACTIVE'
    UNION ALL
    SELECT @dept_img_id, '陈晓岚', '副主任医师', '028-85501231', 'ACTIVE'
) src
LEFT JOIN t_doctor d
       ON d.department_id = src.department_id
      AND d.name = src.name
WHERE src.department_id IS NOT NULL
  AND d.id IS NULL;

SET @doctor_manage_wang := (SELECT id FROM t_doctor WHERE department_id = @dept_manage_id AND name = '王雨婷' LIMIT 1);
SET @doctor_manage_zhao := (SELECT id FROM t_doctor WHERE department_id = @dept_manage_id AND name = '赵文博' LIMIT 1);
SET @doctor_lab_liu := (SELECT id FROM t_doctor WHERE department_id = @dept_lab_id AND name = '刘志远' LIMIT 1);
SET @doctor_img_chen := (SELECT id FROM t_doctor WHERE department_id = @dept_img_id AND name = '陈晓岚' LIMIT 1);

INSERT INTO t_doctor_schedule (department_id, doctor_id, schedule_date, slot, capacity, created_time)
SELECT src.department_id, src.doctor_id, src.schedule_date, src.slot, src.capacity, src.created_time
FROM (
    SELECT @dept_manage_id AS department_id, @doctor_manage_wang AS doctor_id, '2026-03-21' AS schedule_date, '上午' AS slot, 18 AS capacity, '2026-03-20 10:00:00' AS created_time
    UNION ALL
    SELECT @dept_manage_id, @doctor_manage_zhao, '2026-03-21', '下午', 18, '2026-03-20 10:00:00'
    UNION ALL
    SELECT @dept_manage_id, @doctor_manage_wang, '2026-03-22', '上午', 16, '2026-03-20 10:00:00'
    UNION ALL
    SELECT @dept_manage_id, @doctor_manage_zhao, '2026-03-22', '下午', 16, '2026-03-20 10:00:00'
    UNION ALL
    SELECT @dept_lab_id, @doctor_lab_liu, '2026-03-21', '上午', 24, '2026-03-20 10:00:00'
    UNION ALL
    SELECT @dept_lab_id, @doctor_lab_liu, '2026-03-21', '下午', 24, '2026-03-20 10:00:00'
    UNION ALL
    SELECT @dept_img_id, @doctor_img_chen, '2026-03-21', '上午', 12, '2026-03-20 10:00:00'
    UNION ALL
    SELECT @dept_img_id, @doctor_img_chen, '2026-03-22', '下午', 12, '2026-03-20 10:00:00'
    UNION ALL
    SELECT @dept_manage_id, @doctor_manage_wang, '2026-03-24', '上午', 16, '2026-03-20 10:00:00'
    UNION ALL
    SELECT @dept_manage_id, @doctor_manage_zhao, '2026-03-25', '下午', 16, '2026-03-20 10:00:00'
) src
LEFT JOIN t_doctor_schedule s
       ON s.department_id = src.department_id
      AND s.doctor_id = src.doctor_id
      AND s.schedule_date = src.schedule_date
      AND s.slot = src.slot
WHERE src.department_id IS NOT NULL
  AND src.doctor_id IS NOT NULL
  AND s.id IS NULL;

-- 会员评价：补齐报告反馈，便于报告页和满意度统计联调
INSERT INTO t_member_feedback
    (member_id, biz_type, biz_id, score, comment, created_time, updated_time)
SELECT @demo_member_id, 'REPORT', @primary_report_id, 5,
       '报告图表和健康师解读都比较清晰，能快速定位异常项并看到趋势变化。', '2026-03-20 09:10:00', '2026-03-20 09:10:00'
FROM dual
WHERE @demo_member_id IS NOT NULL
  AND @primary_report_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM t_member_feedback
    WHERE member_id = @demo_member_id
      AND biz_type = 'REPORT'
      AND biz_id = @primary_report_id
);
