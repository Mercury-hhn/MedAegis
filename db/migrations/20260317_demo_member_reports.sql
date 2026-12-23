SET @member_id := 82;
SET @address_id := 12;
SET @setmeal_id := 12;
SET @patient_name := '演示会员A';
SET @patient_id_card := '123456789000999999';
SET @institution_name := '成都街道卫生处';

INSERT INTO t_order
    (member_id, orderDate, orderType, orderStatus, setmeal_id, food, sport, healthName,
     suggestion, address_id, patientName, patientIdCard, suggestionStatus)
SELECT @member_id,
       '2026-01-16',
       '微信预约',
       '已到诊',
       @setmeal_id,
       '减少油炸与甜饮，晚餐主食减量，增加绿叶蔬菜和优质蛋白。',
       '每周 5 次快走或骑行，每次 30-40 分钟，避免久坐。',
       '王雨婷',
       '本次体检提示体重与血脂偏高，建议 6 周内持续控油控糖，并建立固定运动节奏。',
       @address_id,
       @patient_name,
       @patient_id_card,
       'APPROVED'
FROM dual
WHERE NOT EXISTS (
    SELECT 1
    FROM t_order
    WHERE member_id = @member_id
      AND orderDate = '2026-01-16'
      AND patientIdCard = @patient_id_card
);

INSERT INTO t_order
    (member_id, orderDate, orderType, orderStatus, setmeal_id, food, sport, healthName,
     suggestion, address_id, patientName, patientIdCard, suggestionStatus)
SELECT @member_id,
       '2026-02-20',
       '微信预约',
       '已到诊',
       @setmeal_id,
       '早餐加入燕麦和鸡蛋，午晚餐控制精制碳水，继续减少高盐外卖。',
       '每周保持 150 分钟有氧运动，配合 2 次轻力量训练。',
       '王雨婷',
       '复查结果较上次改善，建议继续保持饮食管理和运动习惯，1-2 个月后再次复评体脂与血脂。',
       @address_id,
       @patient_name,
       @patient_id_card,
       'APPROVED'
FROM dual
WHERE NOT EXISTS (
    SELECT 1
    FROM t_order
    WHERE member_id = @member_id
      AND orderDate = '2026-02-20'
      AND patientIdCard = @patient_id_card
);

SELECT id INTO @order_a_id
FROM t_order
WHERE member_id = @member_id
  AND orderDate = '2026-01-16'
  AND patientIdCard = @patient_id_card
ORDER BY id DESC
LIMIT 1;

SELECT id INTO @order_b_id
FROM t_order
WHERE member_id = @member_id
  AND orderDate = '2026-02-20'
  AND patientIdCard = @patient_id_card
ORDER BY id DESC
LIMIT 1;

INSERT INTO t_health_report
    (order_id, member_id, report_no, report_date, report_status, risk_level, abnormal_count, indicator_count,
     overall_summary, abnormal_summary, key_indicators, institution_name, published_time, published_by,
     query_count, version_no, created_time, updated_time)
SELECT @order_a_id,
       @member_id,
       'HB-RPT-DEMO-20260116-82',
       '2026-01-16',
       '已发布',
       '中风险',
       2,
       4,
       '本次体检整体处于中风险水平，主要问题集中在 BMI 与血脂，需要持续控制体重并优化饮食结构。',
       'BMI 与总胆固醇偏高，提示超重及脂代谢异常风险，建议规范作息并复查血脂。',
       'BMI 27.6、总胆固醇 6.3 mmol/L',
       @institution_name,
       '2026-01-16 15:30:00',
       '王雨婷',
       0,
       1,
       '2026-01-16 15:30:00',
       '2026-01-16 15:30:00'
FROM dual
WHERE @order_a_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1
      FROM t_health_report
      WHERE report_no = 'HB-RPT-DEMO-20260116-82'
  );

INSERT INTO t_health_report
    (order_id, member_id, report_no, report_date, report_status, risk_level, abnormal_count, indicator_count,
     overall_summary, abnormal_summary, key_indicators, institution_name, published_time, published_by,
     query_count, version_no, created_time, updated_time)
SELECT @order_b_id,
       @member_id,
       'HB-RPT-DEMO-20260220-82',
       '2026-02-20',
       '已发布',
       '低风险',
       1,
       4,
       '复查结果较上次明显改善，血脂与肝功能恢复到较理想范围，仅 BMI 略高，继续控制体重即可。',
       'BMI 仍轻度超标，其余重点指标稳定，建议继续维持规律运动和饮食管理。',
       'BMI 25.1、总胆固醇 4.9 mmol/L',
       @institution_name,
       '2026-02-20 16:10:00',
       '王雨婷',
       0,
       1,
       '2026-02-20 16:10:00',
       '2026-02-20 16:10:00'
FROM dual
WHERE @order_b_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1
      FROM t_health_report
      WHERE report_no = 'HB-RPT-DEMO-20260220-82'
  );

SELECT id INTO @report_a_id
FROM t_health_report
WHERE report_no = 'HB-RPT-DEMO-20260116-82'
LIMIT 1;

SELECT id INTO @report_b_id
FROM t_health_report
WHERE report_no = 'HB-RPT-DEMO-20260220-82'
LIMIT 1;

INSERT INTO t_health_report_version
    (report_id, version_no, report_status, risk_level, abnormal_count, indicator_count,
     overall_summary, abnormal_summary, operation_type, operation_by, change_note, created_time)
SELECT @report_a_id,
       1,
       '已发布',
       '中风险',
       2,
       4,
       '本次体检整体处于中风险水平，主要问题集中在 BMI 与血脂，需要持续控制体重并优化饮食结构。',
       'BMI 与总胆固醇偏高，提示超重及脂代谢异常风险，建议规范作息并复查血脂。',
       'PUBLISH',
       '王雨婷',
       '生成首版演示报告并发布。',
       '2026-01-16 15:30:00'
FROM dual
WHERE @report_a_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1
      FROM t_health_report_version
      WHERE report_id = @report_a_id
        AND version_no = 1
  );

INSERT INTO t_health_report_version
    (report_id, version_no, report_status, risk_level, abnormal_count, indicator_count,
     overall_summary, abnormal_summary, operation_type, operation_by, change_note, created_time)
SELECT @report_b_id,
       1,
       '已发布',
       '低风险',
       1,
       4,
       '复查结果较上次明显改善，血脂与肝功能恢复到较理想范围，仅 BMI 略高，继续控制体重即可。',
       'BMI 仍轻度超标，其余重点指标稳定，建议继续维持规律运动和饮食管理。',
       'PUBLISH',
       '王雨婷',
       '复查报告发布，记录改善趋势。',
       '2026-02-20 16:10:00'
FROM dual
WHERE @report_b_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1
      FROM t_health_report_version
      WHERE report_id = @report_b_id
        AND version_no = 1
  );

INSERT INTO t_health_report_item
    (report_id, member_id, indicator_code, indicator_name, value_num, value_text, unit, ref_min, ref_max, is_abnormal, created_time)
SELECT @report_a_id, @member_id, 'BMI', '体质指数 BMI', 27.60, NULL, 'kg/m2', 18.50, 23.90, 1, '2026-01-16 15:31:00'
FROM dual
WHERE @report_a_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM t_health_report_item WHERE report_id = @report_a_id AND indicator_code = 'BMI'
  );

INSERT INTO t_health_report_item
    (report_id, member_id, indicator_code, indicator_name, value_num, value_text, unit, ref_min, ref_max, is_abnormal, created_time)
SELECT @report_a_id, @member_id, 'TC', '总胆固醇', 6.30, NULL, 'mmol/L', 0.00, 5.20, 1, '2026-01-16 15:31:00'
FROM dual
WHERE @report_a_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM t_health_report_item WHERE report_id = @report_a_id AND indicator_code = 'TC'
  );

INSERT INTO t_health_report_item
    (report_id, member_id, indicator_code, indicator_name, value_num, value_text, unit, ref_min, ref_max, is_abnormal, created_time)
SELECT @report_a_id, @member_id, 'GLU', '空腹血糖', 5.60, NULL, 'mmol/L', 3.90, 6.10, 0, '2026-01-16 15:31:00'
FROM dual
WHERE @report_a_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM t_health_report_item WHERE report_id = @report_a_id AND indicator_code = 'GLU'
  );

INSERT INTO t_health_report_item
    (report_id, member_id, indicator_code, indicator_name, value_num, value_text, unit, ref_min, ref_max, is_abnormal, created_time)
SELECT @report_a_id, @member_id, 'ALT', '谷丙转氨酶', 36.00, NULL, 'U/L', 0.00, 40.00, 0, '2026-01-16 15:31:00'
FROM dual
WHERE @report_a_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM t_health_report_item WHERE report_id = @report_a_id AND indicator_code = 'ALT'
  );

INSERT INTO t_health_report_item
    (report_id, member_id, indicator_code, indicator_name, value_num, value_text, unit, ref_min, ref_max, is_abnormal, created_time)
SELECT @report_b_id, @member_id, 'BMI', '体质指数 BMI', 25.10, NULL, 'kg/m2', 18.50, 23.90, 1, '2026-02-20 16:11:00'
FROM dual
WHERE @report_b_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM t_health_report_item WHERE report_id = @report_b_id AND indicator_code = 'BMI'
  );

INSERT INTO t_health_report_item
    (report_id, member_id, indicator_code, indicator_name, value_num, value_text, unit, ref_min, ref_max, is_abnormal, created_time)
SELECT @report_b_id, @member_id, 'TC', '总胆固醇', 4.90, NULL, 'mmol/L', 0.00, 5.20, 0, '2026-02-20 16:11:00'
FROM dual
WHERE @report_b_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM t_health_report_item WHERE report_id = @report_b_id AND indicator_code = 'TC'
  );

INSERT INTO t_health_report_item
    (report_id, member_id, indicator_code, indicator_name, value_num, value_text, unit, ref_min, ref_max, is_abnormal, created_time)
SELECT @report_b_id, @member_id, 'GLU', '空腹血糖', 5.10, NULL, 'mmol/L', 3.90, 6.10, 0, '2026-02-20 16:11:00'
FROM dual
WHERE @report_b_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM t_health_report_item WHERE report_id = @report_b_id AND indicator_code = 'GLU'
  );

INSERT INTO t_health_report_item
    (report_id, member_id, indicator_code, indicator_name, value_num, value_text, unit, ref_min, ref_max, is_abnormal, created_time)
SELECT @report_b_id, @member_id, 'ALT', '谷丙转氨酶', 29.00, NULL, 'U/L', 0.00, 40.00, 0, '2026-02-20 16:11:00'
FROM dual
WHERE @report_b_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM t_health_report_item WHERE report_id = @report_b_id AND indicator_code = 'ALT'
  );

INSERT INTO t_report_interpretation
    (report_id, member_id, manager_name, content)
SELECT @report_b_id,
       @member_id,
       '王雨婷',
       '从两次报告对比看，体重和血脂均在改善，说明当前饮食控制和运动方案有效。接下来建议继续保持每周 150 分钟有氧运动，晚餐减少精制碳水，争取 6-8 周内将 BMI 控制到 24 以下。'
FROM dual
WHERE @report_b_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM t_report_interpretation WHERE report_id = @report_b_id
  );

SELECT id INTO @interpretation_b_id
FROM t_report_interpretation
WHERE report_id = @report_b_id
LIMIT 1;

INSERT INTO t_report_interpretation_reply
    (interpretation_id, sender_role, sender_name, content, created_time)
SELECT @interpretation_b_id,
       'MEMBER',
       @patient_name,
       '最近控制饮食后体重下降比较慢，还需要额外增加力量训练吗？',
       '2026-02-20 17:10:00'
FROM dual
WHERE @interpretation_b_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1
      FROM t_report_interpretation_reply
      WHERE interpretation_id = @interpretation_b_id
        AND sender_role = 'MEMBER'
        AND sender_name = @patient_name
  );

INSERT INTO t_report_interpretation_reply
    (interpretation_id, sender_role, sender_name, content, created_time)
SELECT @interpretation_b_id,
       'MANAGER',
       '王雨婷',
       '可以每周增加 2 次轻力量训练，例如深蹲、弹力带训练或俯卧撑，以提升基础代谢，但仍应以规律有氧和饮食控制为主。',
       '2026-02-20 17:25:00'
FROM dual
WHERE @interpretation_b_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1
      FROM t_report_interpretation_reply
      WHERE interpretation_id = @interpretation_b_id
        AND sender_role = 'MANAGER'
        AND sender_name = '王雨婷'
  );
