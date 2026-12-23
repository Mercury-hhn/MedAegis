-- Health Boot V2.0 Migration
-- Date: 2026-12-23
-- Purpose:
--   1. Create t_health_kb_chunk and seed >= 30 authoritative physical examination knowledge chunks (RAG)
--   2. Extend t_prompt_template and create t_prompt_template_version for versioned publishing & rollback
--   3. Extend t_ai_call_log with fine-grained AI governance & observability columns

SET NAMES utf8mb4;

-- ============================================================================
-- Helper stored procedure for idempotent column / index additions (MySQL 8.0)
-- ============================================================================
DROP PROCEDURE IF EXISTS `sp_health_v2_add_column_if_missing`;
DELIMITER $$
CREATE PROCEDURE `sp_health_v2_add_column_if_missing`(
    IN p_table VARCHAR(64),
    IN p_column VARCHAR(64),
    IN p_definition VARCHAR(512)
)
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = p_table
          AND COLUMN_NAME = p_column
    ) THEN
        SET @ddl = CONCAT('ALTER TABLE `', p_table, '` ADD COLUMN `', p_column, '` ', p_definition);
        PREPARE stmt FROM @ddl;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END$$
DELIMITER ;

DROP PROCEDURE IF EXISTS `sp_health_v2_add_index_if_missing`;
DELIMITER $$
CREATE PROCEDURE `sp_health_v2_add_index_if_missing`(
    IN p_table VARCHAR(64),
    IN p_index VARCHAR(64),
    IN p_definition VARCHAR(512)
)
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM information_schema.STATISTICS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = p_table
          AND INDEX_NAME = p_index
    ) THEN
        SET @ddl = CONCAT('ALTER TABLE `', p_table, '` ADD ', p_definition);
        PREPARE stmt FROM @ddl;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END$$
DELIMITER ;

-- ============================================================================
-- 1. RAG Medical Examination Knowledge Base Table (t_health_kb_chunk)
-- ============================================================================
CREATE TABLE IF NOT EXISTS `t_health_kb_chunk` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `doc_code` varchar(64) NOT NULL COMMENT '知识切片唯一编码',
  `title` varchar(128) NOT NULL COMMENT '科普标题',
  `category` varchar(64) NOT NULL COMMENT '分类（血常规/血糖/血脂/肝功/肾功/血压/甲状腺/代谢等）',
  `indicator_tags` varchar(255) NOT NULL COMMENT '关联指标标签（逗号分隔，含指标码与中文名）',
  `content` text NOT NULL COMMENT '规范化检验科普与复查指引正文',
  `source_name` varchar(128) NOT NULL COMMENT '权威参考来源标注',
  `enabled` tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否启用 0停用 1启用',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_kb_doc_code` (`doc_code`) USING BTREE,
  KEY `idx_kb_category_enabled` (`category`, `enabled`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='体检指标医学科普与复查指引知识库（RAG）';

-- Seed 36 authoritative medical checkup reference chunks (idempotent upsert by doc_code)
INSERT INTO `t_health_kb_chunk` (`doc_code`, `title`, `category`, `indicator_tags`, `content`, `source_name`, `enabled`)
VALUES
('KB_GLU_01', '空腹血糖（GLU）参考范围与轻度升高解读', '血糖代谢', 'GLU,空腹血糖,血糖,高血糖,糖耐量', '成人静脉空腹血糖常规参考范围为 3.9–6.1 mmol/L。单次空腹血糖处于 6.1–6.9 mmol/L 提示空腹血糖受损可能，需排除熬夜、应激或空腹不足 8 小时干扰。建议减少精制糖与含糖饮料摄入，增加餐后快走等规律有氧运动，并在 2–4 周后规范空腹 8–12 小时复查静脉血糖及糖化血红蛋白（HbA1c）。若空腹血糖达到或超过 7.0 mmol/L，建议尽快携带报告前往内分泌科进一步评估。', '《临床检验参考手册（健康体检分册）》', 1),
('KB_GLU_02', '糖化血红蛋白（HbA1c）与长期血糖监测意义', '血糖代谢', 'HBA1C,糖化血红蛋白,血糖,GLU,控糖', '糖化血红蛋白反映近 2–3 个月的平均血糖水平，不受单日饮食波动影响，健康体检参考上限通常为 6.0%（部分实验室为 6.5%）。若处于 5.7%–6.4% 区间提示血糖调节风险上升，建议结合空腹血糖、餐后 2 小时血糖、体重和腰围综合干预，每 3 个月复查一次以评估生活方式调整效果。', '《中国成人健康体检血糖筛查共识》', 1),
('KB_GLU_03', '空腹血糖偏低的常见原因与注意事项', '血糖代谢', 'GLU,空腹血糖偏低,低血糖', '体检空腹血糖略低于 3.9 mmol/L 且无心慌、出冷汗、手抖等症状时，常见于空腹时间过长或采血前剧烈活动。建议体检后及时进食早餐并避免长时间过度节食；若日常反复出现低血糖症状，需前往医院排查原因。', '《公共健康体检指标解读指南》', 1),
('KB_LIPID_01', '总胆固醇（TC）升高解读与饮食干预要点', '血脂代谢', 'TC,总胆固醇,血脂,高血脂,高胆固醇', '总胆固醇体检常用参考上限为 5.2 mmol/L。轻中度升高常与饱和脂肪酸及反式脂肪摄入过多、缺乏运动、遗传或体重偏高有关。建议减少动物内脏、油炸食品及烘焙糕点摄入，增加燕麦、豆类、深海鱼与绿叶蔬菜，保持每周至少 150 分钟中等强度运动，并于 1–3 个月后空腹 12 小时复查血脂四项。', '《中国血脂管理体检科普指南》', 1),
('KB_LIPID_02', '低密度脂蛋白胆固醇（LDL-C）的心血管风险意义', '血脂代谢', 'LDL,LDL-C,低密度脂蛋白,胆固醇,血脂', '低密度脂蛋白胆固醇俗称“坏胆固醇”，一般健康人群合适水平低于 3.4 mmol/L，理想水平低于 2.6 mmol/L；合并高血压、高血糖或吸烟者目标值更严格。升高时应优先通过限油、减重、戒烟和规律运动改善，并由心血管内科或全科医生结合年龄及综合风险评估是否需要进一步处理。', '《中国血脂管理体检科普指南》', 1),
('KB_LIPID_03', '甘油三酯（TG）升高的生活方式诱因与复查', '血脂代谢', 'TG,甘油三酯,血脂,高脂血症', '甘油三酯参考上限通常为 1.7 mmol/L，受近期高脂饮食、饮酒和甜食影响显著。若体检前 3 天有聚餐或饮酒史，可能引起一过性明显升高。建议清淡饮食、严格限酒、控制精制碳水与体重，规范空腹 12 小时后 2–4 周复查；若持续明显升高（如 ≥5.6 mmol/L）需尽快就医防范胰腺炎风险。', '《临床检验参考手册（健康体检分册）》', 1),
('KB_LIPID_04', '高密度脂蛋白胆固醇（HDL-C）偏低的改善建议', '血脂代谢', 'HDL,HDL-C,高密度脂蛋白,血脂', '高密度脂蛋白胆固醇俗称“好胆固醇”，参考下限一般为 1.0 mmol/L。偏低常与久坐、腹型肥胖、吸烟及甘油三酯偏高并存。规律有氧运动、戒烟、控制腰围并适当以坚果和橄榄油替代动物油脂有助于逐步提升水平。', '《公共健康体检指标解读指南》', 1),
('KB_LIVER_01', '谷丙转氨酶（ALT）升高的常见非病理与病理因素', '肝功能', 'ALT,谷丙转氨酶,转氨酶,肝功,肝功能', 'ALT 是反映肝细胞损伤较敏感的指标，常见参考范围为 0–40 U/L（不同试剂可能为 9–50 U/L）。轻度升高（小于正常上限 2 倍）常见于熬夜、饮酒、脂肪肝、剧烈运动或近期服用某些保健品/药物。建议严格戒酒、规律作息、清淡饮食并避免自行叠加保健品，2–4 周后复查肝功能及肝脏超声；若明显升高或伴乏力、黄疸应尽快到消化内科/肝病科就诊。', '《临床检验参考手册（健康体检分册）》', 1),
('KB_LIVER_02', '谷草转氨酶（AST）与 AST/ALT 比值解读', '肝功能', 'AST,谷草转氨酶,转氨酶,肝功,肝功能', 'AST 分布于肝脏、心肌及骨骼肌，常见参考范围约 0–40 U/L。单纯 AST 轻度升高可能受体检前大强度力量训练影响；若与 ALT 同步升高且持续存在，建议结合肝脏超声、饮酒史和病毒性肝炎筛查进一步由医生综合判断。', '《临床检验参考手册（健康体检分册）》', 1),
('KB_LIVER_03', '谷氨酰转肽酶（GGT）升高与饮酒及脂肪肝关系', '肝功能', 'GGT,谷氨酰转肽酶,转肽酶,肝功,胆道', 'GGT 常见参考上限约为 45–60 U/L，对酒精摄入、脂肪肝及胆道淤积较为敏感。体检发现单纯 GGT 轻度升高者，首要措施为严格戒酒、控体重和低脂饮食，1 个月后复查肝功能全套与肝胆彩超。', '《中国健康体检基本项目专家共识》', 1),
('KB_LIVER_04', '总胆红素（TBIL）轻度升高的常见情况', '肝功能', 'TBIL,总胆红素,直接胆红素,间接胆红素,黄疸,肝功', '总胆红素常规参考范围为 3.4–20.5 μmol/L。若转氨酶与超声均正常、仅总胆红素与间接胆红素轻度偏高，可能与空腹疲劳、轻度脱水或良性体质性胆红素偏高有关。建议保证充足睡眠与饮水后择期复查；如出现皮肤巩膜发黄或尿色深黄应及时就医。', '《公共健康体检指标解读指南》', 1),
('KB_LIVER_05', '超声提示脂肪肝的综合体重与代谢管理', '肝功能', '脂肪肝,FATTY_LIVER,肝脏超声,BMI,ALT,TG', '轻中度脂肪肝在体检中十分常见，常伴随 BMI 偏高、血脂或空腹血糖异常。核心干预方式为循序渐进减重（3–6 个月减轻初始体重 5%–10%）、减少高糖高油饮食与酒精摄入、每周坚持有氧结合抗阻训练，并每 3–6 个月复查肝功与腹部超声。', '《中国健康管理与脂肪肝防治科普》', 1),
('KB_KIDNEY_01', '血清肌酐（CREA）与肾小球滤过功能评估', '肾功能', 'CREA,CR,肌酐,血清肌酐,肾功,肾功能', '血清肌酐受肌肉量、近期高蛋白饮食及肾脏滤过功能共同影响。轻度临界偏高时需结合尿素氮、尿常规蛋白及估算肾小球滤过率（eGFR）综合判断，建议多饮水、避免高盐饮食和滥用止痛药/不明成分偏方，2–4 周后复查肾功能与尿常规；若持续升高建议到肾内科评估。', '《临床检验参考手册（健康体检分册）》', 1),
('KB_KIDNEY_02', '血尿酸（UA）升高与高尿酸血症生活干预', '肾功能', 'UA,尿酸,血尿酸,痛风,嘌呤,肾功', '血尿酸通常男性参考上限约 420 μmol/L、女性约 360 μmol/L。无症状轻度升高建议每日足量饮水（2000 mL 左右，心肾功能正常前提下）、限制啤酒/白酒、含果糖饮料、浓肉汤及部分海鲜内脏摄入，循序渐进控体重，并于 1–3 个月复查。若有关节红肿疼痛或尿酸显著偏高（如 ≥540 μmol/L），应尽快就诊风湿免疫科或内分泌科。', '《中国高尿酸血症健康体检指导建议》', 1),
('KB_KIDNEY_03', '尿素氮（BUN）轻度波动的常见影响因素', '肾功能', 'BUN,UREA,尿素氮,肾功', '尿素氮易受高蛋白饮食、饮水不足或轻度脱水影响。若肌酐与尿常规均正常，单纯尿素氮轻微偏高通常意义有限，建议保持均衡饮食与适度饮水后随常规体检复查即可。', '《公共健康体检指标解读指南》', 1),
('KB_BP_01', '收缩压（BP_SYS）与舒张压（BP_DIA）临界偏高监测指引', '血压心血管', 'BP_SYS,BP_DIA,血压,收缩压,舒张压,高血压', '诊室安静状态下正常血压通常低于 120/80 mmHg，120–139 / 80–89 mmHg 属于正常高值，达到或超过 140/90 mmHg 提示血压偏高。单次体检血压升高可能受紧张（白大衣效应）、排队疲劳或未静坐休息影响。建议连续 7 天早晚规范居家自测血压并记录，每日限盐（<5 g）、控体重、戒烟限酒、规律运动；若非同日多次超过 140/90 mmHg，应携记录前往心内科或全科进一步评估。', '《中国高血压健康管理体检科普指南》', 1),
('KB_BP_02', '居家血压测量的标准规范', '血压心血管', '血压,BP_SYS,BP_DIA,家庭血压,测量方法', '居家测压前应静坐休息 5 分钟，30 分钟内避免咖啡、浓茶、吸烟及运动；取坐位，上臂袖带与心脏保持同一水平，间隔 1–2 分钟测量 2 次取平均值并连续记录 7 天，为复查和医生评估提供可靠依据。', '《中国高血压健康管理体检科普指南》', 1),
('KB_CBC_01', '血常规白细胞（WBC）轻度偏高或偏低解读', '血常规', 'WBC,白细胞,血常规,中性粒细胞,淋巴细胞', '成人白细胞常见参考范围约 3.5–9.5 × 10^9/L。轻度升高常见于近期感冒、咽痛、牙龈炎等轻度感染或应激状态；轻度偏低可见于病毒感染恢复期或个体生理偏低。若无发热或明显不适，建议 2–4 周后复查血常规并对比分类计数；若持续明显异常或伴反复感染、出血倾向应及时就诊血液科。', '《临床检验参考手册（健康体检分册）》', 1),
('KB_CBC_02', '血红蛋白（HGB）与红细胞（RBC）偏低提示贫血风险', '血常规', 'HGB,HB,RBC,血红蛋白,红细胞,贫血,血常规', '血红蛋白偏低提示可能存在贫血，育龄期女性常见于缺铁性贫血，中老年人需注意排查营养吸收或慢性失血因素。建议观察是否伴有头晕、乏力、面色苍白等表现，进一步复查血常规、铁蛋白及网织红细胞，并在医生指导下查明原因后再行规范干预。', '《公共健康体检指标解读指南》', 1),
('KB_CBC_03', '血小板（PLT）异常波动的复查建议', '血常规', 'PLT,血小板,血常规,凝血', '血小板常规参考范围约 125–350 × 10^9/L。轻度偏高可继发于炎症或缺铁；轻度偏低需先排除采血抗凝导致的假性聚集，建议在 1–2 周内复查血常规（必要时手工镜检）；如伴皮肤瘀斑、牙龈鼻腔反复出血应尽快就医。', '《临床检验参考手册（健康体检分册）》', 1),
('KB_THYROID_01', '促甲状腺激素（TSH）偏高或偏低的体检随访', '甲状腺', 'TSH,促甲状腺激素,甲状腺,甲减,甲亢,FT3,FT4', 'TSH 是筛查甲状腺功能最敏感的指标，通常需结合游离三碘甲状腺原氨酸（FT3）、游离甲状腺素（FT4）及甲状腺抗体综合评估。单纯 TSH 轻度偏高而 FT4 正常多提示亚临床倾向，建议 6–8 周后复查甲功全套及甲状腺超声，由内分泌科医生结合症状与年龄判断是否需要干预。', '《中国甲状腺体检筛查科普共识》', 1),
('KB_THYROID_02', '甲状腺超声结节（TI-RADS 分级）复查周期参考', '甲状腺', '甲状腺结节,TI-RADS,甲状腺超声,TSH', '体检超声发现的甲状腺结节多数为良性。TI-RADS 2–3 类良性可能性高，一般建议 6–12 个月定期超声随访对比大小与形态变化；若报告提示 4 类及以上或伴声音嘶哑、颈部压迫感，应携超声原图尽快前往甲状腺外科或内分泌科专科评估。', '《中国甲状腺体检筛查科普共识》', 1),
('KB_BMI_01', '体质指数（BMI）超重/肥胖与腰围综合管理', '体重与代谢', 'BMI,体质指数,体重,超重,肥胖,减重,腰围', '中国成人健康体重 BMI 参考范围为 18.5–23.9 kg/m²，24.0–27.9 kg/m² 为超重，≥28.0 kg/m² 为肥胖。BMI 持续超标常与血脂、血糖、血压和脂肪肝协同进展。建议设定 3–6 个月温和减重 5% 的可执行目标，控制总能量缺口、增加蛋白质与膳食纤维、每周坚持 150–300 分钟有氧及 2 次抗阻训练，并每月跟踪体重和腰围。', '《中国居民超重肥胖健康管理指南》', 1),
('KB_BMI_02', '多期指标持续超标与恢复正常的趋势判读原则', '综合趋势', '趋势,多期对比,持续异常,恢复正常,复查,BMI,GLU,TC,ALT', '体检报告纵向对比比单次数值更具参考价值：若某项指标连续 2 期及以上超出参考范围，说明生活方式风险尚未完全逆转，应作为最高优先级干预目标；若指标较前期呈下降改善趋势并回到参考区间，说明既有干预方向有效，仍建议巩固作息与饮食习惯并在 3–6 个月内复查稳固。', '《中国健康体检基本项目专家共识》', 1),
('KB_URINE_01', '尿常规隐血/红细胞或白细胞阳性复查说明', '尿常规', '尿常规,尿隐血,尿蛋白,尿白细胞,PRO,BLD', '尿常规易受留样污染、女性经期前后、剧烈运动或饮水过少影响。单纯轻度异常建议避开经期、留取晨起清洁中段尿在 1–2 周内复查尿常规及尿沉渣镜检；若伴尿频尿痛、浮肿或持续尿蛋白阳性，应及时前往肾内科或泌尿外科就诊。', '《公共健康体检指标解读指南》', 1),
('KB_ECG_01', '心电图窦性心律不齐与 ST-T 轻度改变解读', '血压心血管', 'ECG,心电图,窦性心律不齐,ST-T,心率', '健康体检心电图常见“窦性心律不齐”或“轻度窦性心动过缓”，若平时无胸闷、胸痛、心悸或晕厥，多属于生理性表现。若报告提示 ST-T 改变、频发早搏或传导阻滞，建议结合既往心电图对比，必要时到心内科完善动态心电图或心脏超声；如出现急性胸痛或呼吸困难应立即就医。', '《中国健康体检基本项目专家共识》', 1),
('KB_LUNG_01', '胸部低剂量 CT 发现肺结节的随访原则', '影像筛查', '肺结节,胸部CT,磨玻璃结节,LDCT', '体检低剂量 CT 检出微小结节非常普遍，绝大多数为良性炎性灶或陈旧病变。通常直径小于 5 mm 的实性微小结节以年度常规复查为主，6–8 mm 或磨玻璃结节需按医生建议在 3–6 个月于同一医院同机复查薄层 CT 对比变化；戒烟和避免二手烟是首要防护措施。', '《中国肺结节健康体检随访科普》', 1),
('KB_HP_01', '碳13/碳14呼气试验幽门螺杆菌（Hp）阳性解读', '消化系统', 'HP,幽门螺杆菌,C13,C14,呼气试验,胃部', '呼气试验阳性提示存在幽门螺杆菌现症感染。日常建议实行分餐制、使用公筷并避免共用餐具，减少辛辣刺激与腌制食品摄入；具体是否需要规范根除治疗及方案选择，应携带报告到消化内科由医生结合胃部症状、年龄及胃镜情况面诊决定，切勿自行购药服用。', '《公共健康体检指标解读指南》', 1),
('KB_TUMOR_01', '体检肿瘤标志物轻度升高的理性看待原则', '肿瘤筛查', 'AFP,CEA,CA125,CA199,PSA,肿瘤标志物', '肿瘤标志物主要用于辅助筛查与动态监测，不具备单独确诊肿瘤的能力。炎症、吸烟、良性囊肿或生理周期均可能导致轻度偏高。建议 4–8 周后在同一实验室复查观察是否呈持续进行性升高，并结合影像学与专科医生意见综合评估，避免过度焦虑。', '《临床检验参考手册（健康体检分册）》', 1),
('KB_HCY_01', '同型半胱氨酸（HCY）升高与营养饮食调节', '血压心血管', 'HCY,同型半胱氨酸,叶酸,心血管,血压', '同型半胱氨酸参考上限一般为 15 μmol/L，偏高与心脑血管风险增加相关，尤其与高血压并存时更需关注。建议增加深绿色蔬菜、豆类、全谷物等富含叶酸和 B 族维生素的食物，戒烟限酒，并由医生评估是否需要进一步随访干预。', '《中国高血压健康管理体检科普指南》', 1),
('KB_BONE_01', '骨密度偏低（骨量减少）的日常预防建议', '骨骼健康', '骨密度,骨量减少,骨质疏松,维生素D,钙', '骨密度 T 值在 -1.0 至 -2.5 之间提示骨量减少。建议日常保证奶制品、豆制品和深色蔬菜摄入，适度户外日照，开展快走、慢跑及轻中度抗阻负重运动，减少浓茶、咖啡与碳酸饮料过量摄入，必要时在医生指导下检测维生素 D 水平。', '《公共健康体检指标解读指南》', 1),
('KB_SLEEP_01', '睡眠障碍与熬夜对多项体检指标的连锁影响', '生活方式', '睡眠,失眠,熬夜,作息,血压,血糖,ALT', '长期睡眠不足（<6 小时/晚）或昼夜节律紊乱容易诱发血压波动、空腹血糖上升、血脂代谢异常及转氨酶轻度升高。建议固定入睡与起床时间、睡前 1 小时远离蓝光屏幕、晚餐不过饱且睡前 6 小时不摄入咖啡因，先建立 2–4 周稳定作息后复查相关指标。', '《居民健康管理生活方式干预手册》', 1),
('KB_DIET_01', '三高与体重管理通用膳食结构原则', '生活方式', '饮食,膳食,控糖,降脂,减重,清淡饮食', '针对血脂、血糖、血压及超重人群，推荐采用“蔬菜占餐盘一半、优质蛋白占四分之一、全谷杂粮占四分之一”的均衡膳食模式；每日烹调用油控制在 25–30 g、食盐 <5 g、添加糖 <25 g，戒含糖饮料，优先选择蒸煮炖拌而非油炸红烧。', '《中国居民膳食指南健康管理摘要》', 1),
('KB_EXERCISE_01', '慢病风险人群安全运动处方科普原则', '生活方式', '运动,锻炼,有氧运动,抗阻训练,减重,血糖,血脂', '成人每周建议累计完成 150–300 分钟中等强度有氧运动（如快走、骑行、游泳，运动时微微出汗但可完整说话），并搭配每周 2 次大肌群抗阻训练。若体检提示血压明显偏高或心电图异常，应循序渐进并在医生评估后再提高运动强度。', '《居民健康管理生活方式干预手册》', 1),
('KB_RECHECK_01', '体检异常指标分级复查与专科转诊指引', '复查总则', '复查,风险等级,高风险,中风险,低风险,就医,转诊', '健康体检异常一般按优先级处理：低风险或单次临界波动可在调整生活方式 1–3 个月后复查；中风险或连续多期超标建议 2–4 周内针对性复查并制订健康管理计划；高风险、指标显著超出上限或伴随胸痛、呼吸困难、明显消瘦、黄疸等症状时，应尽快前往正规医院对应专科就诊。', '《中国健康体检基本项目专家共识》', 1),
('KB_SAFETY_01', '医疗 AI 辅助解读合规边界与非诊疗声明', '合规安全', '免责声明,非诊疗,处方,确诊,停药,安全边界', '体检 AI 助手仅提供检验指标科普、多期趋势归纳与一般性生活方式健康管理参考，不能替代执业医师面诊，不提供疾病确诊结论、具体处方药品名称/剂量推荐，亦不建议用户自行调整或停用正在服用的处方药物。任何用药调整或症状加重均应及时咨询正规医院临床医生。', '《互联网医疗健康信息服务合规指引》', 1)
ON DUPLICATE KEY UPDATE
  `title` = VALUES(`title`),
  `category` = VALUES(`category`),
  `indicator_tags` = VALUES(`indicator_tags`),
  `content` = VALUES(`content`),
  `source_name` = VALUES(`source_name`),
  `enabled` = VALUES(`enabled`),
  `updated_time` = CURRENT_TIMESTAMP;

-- ============================================================================
-- 2. Prompt Template Versioning (t_prompt_template & t_prompt_template_version)
-- ============================================================================
CALL `sp_health_v2_add_column_if_missing`('t_prompt_template', 'current_version', 'int(11) NOT NULL DEFAULT 1 COMMENT ''当前生效版本号''');
CALL `sp_health_v2_add_column_if_missing`('t_prompt_template', 'status', 'varchar(16) NOT NULL DEFAULT ''ACTIVE'' COMMENT ''状态 DRAFT/ACTIVE/ARCHIVED''');
CALL `sp_health_v2_add_column_if_missing`('t_prompt_template', 'change_note', 'varchar(255) NULL DEFAULT NULL COMMENT ''版本变更说明''');
CALL `sp_health_v2_add_column_if_missing`('t_prompt_template', 'published_by', 'varchar(64) NULL DEFAULT NULL COMMENT ''发布人''');
CALL `sp_health_v2_add_column_if_missing`('t_prompt_template', 'published_time', 'datetime NULL DEFAULT NULL COMMENT ''发布时间''');

CREATE TABLE IF NOT EXISTS `t_prompt_template_version` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `template_code` varchar(64) NOT NULL COMMENT '模板编码',
  `version` int(11) NOT NULL COMMENT '版本号（同一 code 内自增）',
  `name` varchar(64) NOT NULL COMMENT '模板名称',
  `scene` varchar(32) NOT NULL DEFAULT 'AI' COMMENT '场景',
  `system_tpl` text NOT NULL COMMENT 'system 提示词模板',
  `user_tpl` text NOT NULL COMMENT 'user 提示词模板',
  `status` varchar(16) NOT NULL DEFAULT 'DRAFT' COMMENT '版本状态 DRAFT/ACTIVE/ARCHIVED',
  `change_note` varchar(255) NULL DEFAULT NULL COMMENT '版本变更说明',
  `published_by` varchar(64) NULL DEFAULT NULL COMMENT '发布/操作人',
  `published_time` datetime NULL DEFAULT NULL COMMENT '发布时间',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_prompt_tpl_code_ver` (`template_code`, `version`) USING BTREE,
  KEY `idx_prompt_ver_code_status` (`template_code`, `status`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='AI 提示词模板版本历史与回滚表';

-- Backfill initial v1 snapshot for existing t_prompt_template rows (idempotent)
UPDATE `t_prompt_template`
SET `status` = CASE WHEN `enabled` = 1 THEN 'ACTIVE' ELSE 'ARCHIVED' END,
    `published_by` = IFNULL(`published_by`, 'system'),
    `published_time` = IFNULL(`published_time`, IFNULL(`updated_time`, NOW())),
    `change_note` = IFNULL(`change_note`, 'V2.0 迁移初始化 v1 版本')
WHERE `published_time` IS NULL;

INSERT IGNORE INTO `t_prompt_template_version`
  (`template_code`, `version`, `name`, `scene`, `system_tpl`, `user_tpl`, `status`, `change_note`, `published_by`, `published_time`, `created_time`)
SELECT
  t.`code`,
  IFNULL(t.`current_version`, 1),
  t.`name`,
  t.`scene`,
  t.`system_tpl`,
  t.`user_tpl`,
  CASE WHEN t.`enabled` = 1 THEN 'ACTIVE' ELSE 'ARCHIVED' END,
  IFNULL(t.`change_note`, 'V2.0 迁移初始化 v1 版本'),
  IFNULL(t.`published_by`, 'system'),
  IFNULL(t.`published_time`, IFNULL(t.`updated_time`, NOW())),
  IFNULL(t.`created_time`, NOW())
FROM `t_prompt_template` t;

-- ============================================================================
-- 3. Fine-grained AI Call Log Extensions (t_ai_call_log)
-- ============================================================================
CALL `sp_health_v2_add_column_if_missing`('t_ai_call_log', 'prompt_version', 'int(11) NOT NULL DEFAULT 1 COMMENT ''提示词模板版本号''');
CALL `sp_health_v2_add_column_if_missing`('t_ai_call_log', 'provider_name', 'varchar(64) NULL DEFAULT ''deepseek-primary'' COMMENT ''模型提供方名称''');
CALL `sp_health_v2_add_column_if_missing`('t_ai_call_log', 'model_name', 'varchar(64) NULL DEFAULT NULL COMMENT ''实际调用模型名称''');
CALL `sp_health_v2_add_column_if_missing`('t_ai_call_log', 'prompt_tokens', 'int(11) NOT NULL DEFAULT 0 COMMENT ''输入 Token 数''');
CALL `sp_health_v2_add_column_if_missing`('t_ai_call_log', 'completion_tokens', 'int(11) NOT NULL DEFAULT 0 COMMENT ''输出 Token 数''');
CALL `sp_health_v2_add_column_if_missing`('t_ai_call_log', 'latency_ms', 'int(11) NOT NULL DEFAULT 0 COMMENT ''端到端耗时(ms)''');
CALL `sp_health_v2_add_column_if_missing`('t_ai_call_log', 'guardrail_action', 'varchar(32) NOT NULL DEFAULT ''PASS'' COMMENT ''PASS/INPUT_MASKED/INPUT_BLOCKED/OUTPUT_BLOCKED''');
CALL `sp_health_v2_add_column_if_missing`('t_ai_call_log', 'schema_valid', 'tinyint(1) NOT NULL DEFAULT 1 COMMENT ''结构化JSON校验是否通过 0/1''');
CALL `sp_health_v2_add_column_if_missing`('t_ai_call_log', 'fallback_used', 'tinyint(1) NOT NULL DEFAULT 0 COMMENT ''是否触发容灾/降级 0/1''');
CALL `sp_health_v2_add_column_if_missing`('t_ai_call_log', 'citation_count', 'int(11) NOT NULL DEFAULT 0 COMMENT ''有效知识库引用条数''');

CALL `sp_health_v2_add_index_if_missing`('t_ai_call_log', 'idx_ai_log_created_guardrail', 'INDEX `idx_ai_log_created_guardrail` (`created_time`, `guardrail_action`) USING BTREE');

-- Backfill legacy rows safely
UPDATE `t_ai_call_log`
SET `model_name` = IFNULL(`model_name`, `model`),
    `latency_ms` = CASE WHEN `latency_ms` = 0 AND `duration_ms` > 0 THEN `duration_ms` ELSE `latency_ms` END,
    `provider_name` = CASE
        WHEN `error_message` = 'LOCAL_FALLBACK' THEN 'local-rule-engine'
        ELSE IFNULL(`provider_name`, 'deepseek-primary')
    END,
    `fallback_used` = CASE WHEN `error_message` = 'LOCAL_FALLBACK' THEN 1 ELSE `fallback_used` END,
    `guardrail_action` = CASE
        WHEN `blocked` = 1 THEN 'INPUT_BLOCKED'
        WHEN `masked` = 1 THEN 'INPUT_MASKED'
        ELSE IFNULL(`guardrail_action`, 'PASS')
    END
WHERE `model_name` IS NULL OR `latency_ms` = 0;

-- Cleanup helper procedures
DROP PROCEDURE IF EXISTS `sp_health_v2_add_column_if_missing`;
DROP PROCEDURE IF EXISTS `sp_health_v2_add_index_if_missing`;
