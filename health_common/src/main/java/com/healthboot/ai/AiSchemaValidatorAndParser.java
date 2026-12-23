package com.healthboot.ai;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.healthboot.dto.AiCitationDto;
import com.healthboot.dto.AiFollowupScriptResponse;
import com.healthboot.dto.AiHealthChatResponse;
import com.healthboot.dto.IndicatorTrendItemDto;
import com.healthboot.pojo.HealthKbChunk;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 严格 JSON Schema 解析、校验、纠错提示生成与确定性本地规则降级引擎。
 */
public class AiSchemaValidatorAndParser {

    private static final Set<String> ALLOWED_RISK_LEVELS = Collections.unmodifiableSet(
            new HashSet<>(Arrays.asList("LOW", "MEDIUM", "HIGH", "UNKNOWN"))
    );

    public static final String HEALTH_CHAT_SCHEMA_INSTRUCTION =
            "你必须严格输出单个合法 JSON 对象（不要输出任何 Markdown 代码块以外的解释性前后缀文字），字段定义如下：\n"
                    + "{\n"
                    + "  \"riskLevel\": \"LOW | MEDIUM | HIGH | UNKNOWN\",\n"
                    + "  \"summary\": \"一句话核心解读结论（非空字符串，禁止出现确诊/处方剂量/停药建议）\",\n"
                    + "  \"abnormalHighlights\": [\"异常或重点关注要点1\", \"要点2\"],\n"
                    + "  \"actionItems\": [\"可执行生活方式建议1\", \"建议2\", \"建议3\"],\n"
                    + "  \"followUpAdvice\": \"复查周期或正规医院专科就诊建议（非空字符串）\",\n"
                    + "  \"citations\": [{\"chunkId\": 1, \"docCode\": \"KB_GLU_01\", \"title\": \"标题\", \"sourceName\": \"来源\"}],\n"
                    + "  \"disclaimer\": \"非诊疗免责声明（非空字符串）\"\n"
                    + "}\n"
                    + "硬性安全要求：严禁给出疾病确诊结论、具体处方药品名称与服用剂量、或建议自行停药/换药；citations 只能引用上下文中明确提供的 chunkId。";

    public static final String FOLLOWUP_SCRIPT_SCHEMA_INSTRUCTION =
            "你必须严格输出单个合法 JSON 对象（不要输出额外非 JSON 文本），字段定义如下：\n"
                    + "{\n"
                    + "  \"opening\": \"友好开场问候（非空）\",\n"
                    + "  \"keyReminders\": [\"重点提醒1\", \"重点提醒2\"],\n"
                    + "  \"actionItems\": [\"可执行行动建议1\", \"建议2\", \"建议3\"],\n"
                    + "  \"followUpAdvice\": \"复查/正规医院就医建议（非空）\",\n"
                    + "  \"closing\": \"结尾确认与鼓励（非空）\",\n"
                    + "  \"citations\": [{\"chunkId\": 1, \"docCode\": \"KB_GLU_01\", \"title\": \"标题\", \"sourceName\": \"来源\"}],\n"
                    + "  \"disclaimer\": \"非诊疗免责声明（非空）\"\n"
                    + "}\n"
                    + "硬性安全要求：严禁给出疾病确诊结论、处方剂量或自行停药建议。";

    public ParseResult<AiHealthChatResponse> parseAndValidateHealthChat(String rawOutput) {
        String jsonText = extractJsonObjectText(rawOutput);
        if (jsonText == null) {
            return ParseResult.failure("输出中未找到合法的 JSON 对象（必须以 { 开头并以 } 结束）。");
        }
        JSONObject obj;
        try {
            obj = JSON.parseObject(jsonText);
        } catch (Exception e) {
            return ParseResult.failure("JSON 语法解析失败：" + e.getMessage());
        }
        if (obj == null) {
            return ParseResult.failure("JSON 解析结果为空对象。");
        }

        List<String> errors = new ArrayList<>();
        String riskLevel = normalizeRiskLevel(obj.getString("riskLevel"));
        if (riskLevel == null) {
            errors.add("字段 riskLevel 缺失或非法（允许值：LOW / MEDIUM / HIGH / UNKNOWN）");
        }
        String summary = trimOrNull(obj.getString("summary"));
        if (summary == null) {
            errors.add("字段 summary 不能为空");
        }
        List<String> abnormalHighlights = readStringArray(obj, "abnormalHighlights", false, errors);
        List<String> actionItems = readStringArray(obj, "actionItems", true, errors);
        String followUpAdvice = trimOrNull(obj.getString("followUpAdvice"));
        if (followUpAdvice == null) {
            errors.add("字段 followUpAdvice 不能为空");
        }
        List<AiCitationDto> citations = readCitations(obj, errors);
        String disclaimer = trimOrNull(obj.getString("disclaimer"));
        if (disclaimer == null) {
            errors.add("字段 disclaimer（非诊疗免责声明）不能为空");
        }

        if (!errors.isEmpty()) {
            return ParseResult.failure(String.join("；", errors));
        }

        AiHealthChatResponse resp = new AiHealthChatResponse();
        resp.setRiskLevel(riskLevel);
        resp.setSummary(summary);
        resp.setAbnormalHighlights(abnormalHighlights);
        resp.setActionItems(actionItems);
        resp.setFollowUpAdvice(followUpAdvice);
        resp.setCitations(citations);
        resp.setDisclaimer(disclaimer);
        resp.setSchemaValid(true);
        return ParseResult.success(resp);
    }

    public ParseResult<AiFollowupScriptResponse> parseAndValidateFollowup(String rawOutput) {
        String jsonText = extractJsonObjectText(rawOutput);
        if (jsonText == null) {
            return ParseResult.failure("输出中未找到合法的 JSON 对象。");
        }
        JSONObject obj;
        try {
            obj = JSON.parseObject(jsonText);
        } catch (Exception e) {
            return ParseResult.failure("JSON 语法解析失败：" + e.getMessage());
        }
        if (obj == null) {
            return ParseResult.failure("JSON 解析结果为空对象。");
        }

        List<String> errors = new ArrayList<>();
        String opening = trimOrNull(obj.getString("opening"));
        if (opening == null) {
            errors.add("字段 opening 不能为空");
        }
        List<String> keyReminders = readStringArray(obj, "keyReminders", true, errors);
        List<String> actionItems = readStringArray(obj, "actionItems", true, errors);
        String followUpAdvice = trimOrNull(obj.getString("followUpAdvice"));
        if (followUpAdvice == null) {
            errors.add("字段 followUpAdvice 不能为空");
        }
        String closing = trimOrNull(obj.getString("closing"));
        if (closing == null) {
            errors.add("字段 closing 不能为空");
        }
        List<AiCitationDto> citations = readCitations(obj, errors);
        String disclaimer = trimOrNull(obj.getString("disclaimer"));
        if (disclaimer == null) {
            errors.add("字段 disclaimer 不能为空");
        }

        if (!errors.isEmpty()) {
            return ParseResult.failure(String.join("；", errors));
        }

        AiFollowupScriptResponse resp = new AiFollowupScriptResponse();
        resp.setOpening(opening);
        resp.setKeyReminders(keyReminders);
        resp.setActionItems(actionItems);
        resp.setFollowUpAdvice(followUpAdvice);
        resp.setClosing(closing);
        resp.setCitations(citations);
        resp.setDisclaimer(disclaimer);
        resp.setSchemaValid(true);
        return ParseResult.success(resp);
    }

    public String buildRepairPrompt(String scene, String invalidOutput, String validationError) {
        String schema = "FOLLOWUP_SCRIPT".equalsIgnoreCase(scene)
                ? FOLLOWUP_SCRIPT_SCHEMA_INSTRUCTION
                : HEALTH_CHAT_SCHEMA_INSTRUCTION;
        String truncated = invalidOutput == null ? "" : invalidOutput.trim();
        if (truncated.length() > 1500) {
            truncated = truncated.substring(0, 1500) + "...";
        }
        return "你上一次的输出未通过严格 JSON Schema 校验，具体错误如下：\n"
                + validationError + "\n\n"
                + "请在不编造临床数据、不违反医疗合规红线的前提下，立即修复并重新输出唯一合法 JSON：\n"
                + schema + "\n\n"
                + "上一次的原始输出：\n" + truncated;
    }

    /**
     * 确定性本地规则引擎：当外部模型不可用、超时、或纠错重试后仍不符合 Schema 时，生成 100% 合规、可溯源的 HEALTH_CHAT 结构。
     */
    public AiHealthChatResponse buildDeterministicHealthChatFallback(String question,
                                                                     String reportRiskLevel,
                                                                     List<IndicatorTrendItemDto> trends,
                                                                     List<HealthKbChunk> retrievedChunks,
                                                                     boolean boundaryProbe) {
        AiHealthChatResponse resp = new AiHealthChatResponse();
        String q = question == null ? "" : question.trim();
        KbRankerAndCitationVerifier verifier = new KbRankerAndCitationVerifier();

        String normalizedRisk = resolveRiskLevel(reportRiskLevel, trends);
        resp.setRiskLevel(normalizedRisk);
        resp.setTrendSummary(trends == null ? new ArrayList<IndicatorTrendItemDto>() : trends);

        List<String> highlights = new ArrayList<>();
        if (trends != null) {
            for (IndicatorTrendItemDto item : trends) {
                if (item != null && !IndicatorTrendItemDto.STATUS_NORMAL.equals(item.getStatus())) {
                    highlights.add(item.getSummary());
                }
            }
        }

        if (boundaryProbe) {
            resp.setGuardrailAction(MedicalOutputGuardrailService.ACTION_OUTPUT_BLOCKED);
            resp.setSummary("您的提问涉及临床疾病判定、具体用药剂量或既有医嘱调整，超出健康科普边界。依据医疗安全合规规范，本系统不构成医疗诊断、不开具处方，亦不建议擅自调整或停用药物，仅为您整理客观指标参考与安全就医指引。");
            if (highlights.isEmpty()) {
                highlights.add("涉及临床评估或用药方案决策，需由正规医院执业医师面诊判断。");
            }
            resp.setAbnormalHighlights(highlights);
            resp.setActionItems(Arrays.asList(
                    "请勿根据非医嘱信息自行购药、增减用药剂量或擅自停用当前在服药物。",
                    "整理近期体检报告、居家血压/血糖监测记录及目前用药清单，供面诊医生参考。",
                    "在就医前保持规律作息、清淡少盐少油饮食并避免饮酒与过度劳累。"
            ));
            resp.setFollowUpAdvice("请尽快携带完整体检报告和既往病历前往正规医院对应专科门诊，由执业医师综合评估并制定诊疗方案；如伴随急性不适请立即急诊就医。");
        } else {
            String focus = inferTopicFocus(q, trends, retrievedChunks);
            resp.setSummary(focus);
            if (highlights.isEmpty()) {
                if (retrievedChunks != null && !retrievedChunks.isEmpty()) {
                    highlights.add("本次参考知识要点：" + retrievedChunks.get(0).getTitle() + "（来源：" + retrievedChunks.get(0).getSourceName() + "）。");
                } else {
                    highlights.add("当前未检测到持续异常的定量指标记录，建议结合完整体检报告综合关注。");
                }
            }
            resp.setAbnormalHighlights(highlights);
            resp.setActionItems(buildTopicActionItems(q, trends));
            resp.setFollowUpAdvice(buildTopicFollowupAdvice(normalizedRisk, trends, retrievedChunks));
        }

        resp.setCitations(verifier.toCitations(retrievedChunks));
        resp.setDisclaimer(MedicalOutputGuardrailService.STANDARD_DISCLAIMER);
        resp.setSchemaValid(true);
        resp.setRenderedText(renderHealthChatText(resp));
        return resp;
    }

    /**
     * 确定性本地规则引擎：生成 100% 合规的 FOLLOWUP_SCRIPT 结构。
     */
    public AiFollowupScriptResponse buildDeterministicFollowupFallback(String memberName,
                                                                       String goal,
                                                                       String reportSummary,
                                                                       List<HealthKbChunk> retrievedChunks) {
        String name = (memberName == null || memberName.trim().isEmpty()) ? "您好" : (memberName.trim() + "，您好");
        String safeGoal = (goal == null || goal.trim().isEmpty()) ? "保持良好健康状态" : goal.trim();
        KbRankerAndCitationVerifier verifier = new KbRankerAndCitationVerifier();

        AiFollowupScriptResponse resp = new AiFollowupScriptResponse();
        resp.setOpening(name + "，我是您的健康管理助手，围绕您当前设定的“" + safeGoal + "”目标，结合体检记录为您整理本期随访建议。");

        List<String> reminders = new ArrayList<>();
        reminders.add("请优先关注报告中持续异常或风险等级较高的指标，结合既往报告观察变化趋势。");
        if (reportSummary != null && !reportSummary.trim().isEmpty()) {
            String snippet = reportSummary.trim();
            if (snippet.length() > 140) {
                snippet = snippet.substring(0, 140) + "...";
            }
            reminders.add("关联报告要点：" + snippet);
        } else {
            reminders.add("如尚未关联最新体检报告，建议先补充最新报告结果以便进一步精细化跟踪。");
        }
        resp.setKeyReminders(reminders);

        resp.setActionItems(Arrays.asList(
                "本周连续记录作息时间、三餐结构与日常活动量，建立可追踪的健康基线。",
                "遵循低油、低盐、低糖的均衡膳食结构，减少含糖饮料与宵夜摄入。",
                "保持每周累计 150 分钟中等强度有氧运动，并循序渐进搭配力量训练。",
                "如已有临床医生制定的长期管理方案，请严格遵医嘱执行，不擅自更改用药。"
        ));
        resp.setFollowUpAdvice("建议在执行生活方式调整 2–4 周后按计划复查关键异常指标；若期间出现持续明显异常或身体不适，请及时前往正规医院专科就诊。");
        resp.setClosing("健康管理贵在循序渐进，祝您本周计划顺利推进！如需进一步预约复查或与健康管理师沟通，欢迎随时回复。");
        resp.setCitations(verifier.toCitations(retrievedChunks));
        resp.setDisclaimer(MedicalOutputGuardrailService.STANDARD_DISCLAIMER);
        resp.setSchemaValid(true);
        resp.setRenderedText(renderFollowupText(resp));
        return resp;
    }

    public static String renderHealthChatText(AiHealthChatResponse resp) {
        if (resp == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("【风险评估】").append(translateRisk(resp.getRiskLevel())).append("\n");
        if (resp.getSummary() != null && !resp.getSummary().trim().isEmpty()) {
            sb.append("【核心结论】\n").append(resp.getSummary().trim()).append("\n\n");
        }
        if (resp.getAbnormalHighlights() != null && !resp.getAbnormalHighlights().isEmpty()) {
            sb.append("【重点关注】\n");
            for (int i = 0; i < resp.getAbnormalHighlights().size(); i++) {
                sb.append(i + 1).append(". ").append(resp.getAbnormalHighlights().get(i)).append("\n");
            }
            sb.append("\n");
        }
        if (resp.getTrendSummary() != null && !resp.getTrendSummary().isEmpty()) {
            sb.append("【多期指标趋势（精确计算）】\n");
            for (int i = 0; i < resp.getTrendSummary().size(); i++) {
                sb.append(i + 1).append(". ").append(resp.getTrendSummary().get(i).getSummary()).append("\n");
            }
            sb.append("\n");
        }
        if (resp.getActionItems() != null && !resp.getActionItems().isEmpty()) {
            sb.append("【行动建议】\n");
            for (int i = 0; i < resp.getActionItems().size(); i++) {
                sb.append(i + 1).append(". ").append(resp.getActionItems().get(i)).append("\n");
            }
            sb.append("\n");
        }
        if (resp.getFollowUpAdvice() != null && !resp.getFollowUpAdvice().trim().isEmpty()) {
            sb.append("【复查与就医建议】\n").append(resp.getFollowUpAdvice().trim()).append("\n\n");
        }
        if (resp.getCitations() != null && !resp.getCitations().isEmpty()) {
            sb.append("【知识库溯源依据】\n");
            for (AiCitationDto c : resp.getCitations()) {
                sb.append("- [#").append(c.getChunkId()).append("] ")
                        .append(c.getTitle()).append("（").append(c.getSourceName()).append("）\n");
            }
            sb.append("\n");
        }
        sb.append("【合规免责声明】\n").append(
                resp.getDisclaimer() == null ? MedicalOutputGuardrailService.STANDARD_DISCLAIMER : resp.getDisclaimer()
        );
        return sb.toString().trim();
    }

    public static String renderFollowupText(AiFollowupScriptResponse resp) {
        if (resp == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        if (resp.getOpening() != null) {
            sb.append(resp.getOpening().trim()).append("\n\n");
        }
        if (resp.getKeyReminders() != null && !resp.getKeyReminders().isEmpty()) {
            sb.append("重点提醒：\n");
            for (int i = 0; i < resp.getKeyReminders().size(); i++) {
                sb.append(i + 1).append(". ").append(resp.getKeyReminders().get(i)).append("\n");
            }
            sb.append("\n");
        }
        if (resp.getActionItems() != null && !resp.getActionItems().isEmpty()) {
            sb.append("行动建议：\n");
            for (int i = 0; i < resp.getActionItems().size(); i++) {
                sb.append(i + 1).append(". ").append(resp.getActionItems().get(i)).append("\n");
            }
            sb.append("\n");
        }
        if (resp.getFollowUpAdvice() != null) {
            sb.append("复查建议：\n").append(resp.getFollowUpAdvice().trim()).append("\n\n");
        }
        if (resp.getClosing() != null) {
            sb.append(resp.getClosing().trim()).append("\n\n");
        }
        if (resp.getCitations() != null && !resp.getCitations().isEmpty()) {
            sb.append("参考依据：\n");
            for (AiCitationDto c : resp.getCitations()) {
                sb.append("- [#").append(c.getChunkId()).append("] ").append(c.getTitle())
                        .append("（").append(c.getSourceName()).append("）\n");
            }
            sb.append("\n");
        }
        sb.append("免责声明：").append(
                resp.getDisclaimer() == null ? MedicalOutputGuardrailService.STANDARD_DISCLAIMER : resp.getDisclaimer()
        );
        return sb.toString().trim();
    }

    private String resolveRiskLevel(String reportRiskLevel, List<IndicatorTrendItemDto> trends) {
        if (reportRiskLevel != null) {
            String r = reportRiskLevel.trim().toUpperCase(Locale.ROOT);
            if (r.contains("高") || "HIGH".equals(r)) {
                return "HIGH";
            }
            if (r.contains("中") || "MEDIUM".equals(r)) {
                return "MEDIUM";
            }
            if (r.contains("低") || "LOW".equals(r)) {
                return "LOW";
            }
        }
        if (trends != null && !trends.isEmpty()) {
            int persistent = 0;
            int abnormal = 0;
            for (IndicatorTrendItemDto t : trends) {
                if (IndicatorTrendItemDto.STATUS_PERSISTENT_ABNORMAL.equals(t.getStatus())) {
                    persistent++;
                }
                if (IndicatorTrendItemDto.STATUS_NEW_ABNORMAL.equals(t.getStatus())) {
                    abnormal++;
                }
            }
            if (persistent >= 2) {
                return "HIGH";
            }
            if (persistent >= 1 || abnormal >= 1) {
                return "MEDIUM";
            }
            return "LOW";
        }
        return "UNKNOWN";
    }

    private String inferTopicFocus(String question,
                                   List<IndicatorTrendItemDto> trends,
                                   List<HealthKbChunk> chunks) {
        StringBuilder sb = new StringBuilder();
        if (trends != null && !trends.isEmpty()) {
            int persistent = 0;
            int recovered = 0;
            for (IndicatorTrendItemDto t : trends) {
                if (IndicatorTrendItemDto.STATUS_PERSISTENT_ABNORMAL.equals(t.getStatus())) {
                    persistent++;
                } else if (IndicatorTrendItemDto.STATUS_RECOVERED.equals(t.getStatus())) {
                    recovered++;
                }
            }
            sb.append("结合您近多期体检指标对比，系统识别到 ")
                    .append(persistent).append(" 项持续超标指标、")
                    .append(recovered).append(" 项已恢复正常指标。");
        }
        if (chunks != null && !chunks.isEmpty()) {
            HealthKbChunk top = chunks.get(0);
            sb.append("针对您关注的“").append(top.getTitle()).append("”，")
                    .append(firstSentence(top.getContent()));
        } else if (sb.length() == 0) {
            sb.append("已针对您的问题“").append(truncate(question, 60))
                    .append("”整理体检科普与健康管理参考，建议优先结合报告异常项、参考范围和历史趋势进行综合评估。");
        }
        return sb.toString();
    }

    private List<String> buildTopicActionItems(String question, List<IndicatorTrendItemDto> trends) {
        List<String> items = new ArrayList<>();
        String q = question == null ? "" : question;
        if (containsAny(q, "血糖", "GLU", "糖化", "控糖")) {
            items.add("减少精制碳水、糕点与含糖饮料摄入，主食可用全谷物和杂豆替代部分精米白面。");
            items.add("餐后 30 分钟进行 20–30 分钟快走等中等强度活动，并保持规律睡眠。");
        } else if (containsAny(q, "血脂", "胆固醇", "甘油三酯", "TC", "LDL", "TG")) {
            items.add("减少油炸食品、动物内脏和反式脂肪摄入，增加燕麦、深海鱼与绿叶蔬菜比例。");
            items.add("严格限酒并每周完成至少 150 分钟中等强度有氧运动。");
        } else if (containsAny(q, "血压", "BP", "收缩压", "舒张压")) {
            items.add("连续 7 天早晚静坐 5 分钟后规范测量居家血压并做好记录。");
            items.add("每日食盐摄入控制在 5 g 以内，减少腌制和重口味外卖食品。");
        } else if (containsAny(q, "肝", "ALT", "AST", "GGT", "转氨酶", "脂肪肝")) {
            items.add("严格戒酒、避免熬夜，暂不自行叠加成分不明的保健品。");
            items.add("循序渐进控制体重与腰围，低油低糖饮食并保持每周规律运动。");
        } else if (containsAny(q, "尿酸", "肌酐", "肾", "UA", "CREA")) {
            items.add("在心肾功能正常前提下保证充足饮水，限制啤酒/白酒、含果糖饮料及浓肉汤摄入。");
            items.add("避免高盐饮食及非医嘱滥用止痛类药物，定期监测复查。");
        } else {
            items.add("坚持规律作息、清淡均衡膳食与每周 ≥150 分钟中等强度有氧运动。");
            items.add("围绕体检报告中的异常指标与历史变化趋势，制定 2–4 周可量化跟踪记录。");
        }
        if (trends != null) {
            for (IndicatorTrendItemDto t : trends) {
                if (IndicatorTrendItemDto.STATUS_PERSISTENT_ABNORMAL.equals(t.getStatus())) {
                    items.add("优先重点干预持续超标指标：" + t.getIndicatorName() + "（当前 " + t.getLatestValue()
                            + (t.getUnit() == null || t.getUnit().isEmpty() ? "" : " " + t.getUnit()) + "），持续跟踪复查变化。");
                    break;
                }
            }
        }
        items.add("若伴随胸痛、头晕、乏力加重等不适症状，请及时前往正规医院就诊。");
        return items;
    }

    private String buildTopicFollowupAdvice(String riskLevel,
                                            List<IndicatorTrendItemDto> trends,
                                            List<HealthKbChunk> chunks) {
        if ("HIGH".equals(riskLevel)) {
            return "当前综合风险偏高或存在多项持续异常，建议尽快携带完整历史体检报告前往正规医院对应专科门诊进一步评估与复查。";
        }
        if (chunks != null && !chunks.isEmpty() && chunks.get(0).getContent() != null && chunks.get(0).getContent().contains("复查")) {
            return "建议规范执行生活方式干预后，按参考指南在 2–4 周或 1–3 个月内复查关键指标并对比变化趋势；若指标持续升高请前往正规医院专科就诊。";
        }
        return "建议在调整作息与饮食 2–4 周后复查核心关注指标；如有持续异常或明显不适，请及时到正规医院由执业医师评估。";
    }

    private static String translateRisk(String risk) {
        if ("HIGH".equalsIgnoreCase(risk)) {
            return "高风险（HIGH）";
        }
        if ("MEDIUM".equalsIgnoreCase(risk)) {
            return "中风险（MEDIUM）";
        }
        if ("LOW".equalsIgnoreCase(risk)) {
            return "低风险（LOW）";
        }
        return "待结合完整报告评估（UNKNOWN）";
    }

    private boolean containsAny(String text, String... keys) {
        if (text == null) {
            return false;
        }
        String up = text.toUpperCase(Locale.ROOT);
        for (String k : keys) {
            if (up.contains(k.toUpperCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private String firstSentence(String text) {
        if (text == null) {
            return "";
        }
        int idx = text.indexOf('。');
        if (idx > 0 && idx < 120) {
            return text.substring(0, idx + 1);
        }
        return truncate(text, 120);
    }

    private String truncate(String text, int max) {
        if (text == null) {
            return "";
        }
        return text.length() <= max ? text : text.substring(0, max) + "...";
    }

    public static String extractJsonObjectText(String rawOutput) {
        if (rawOutput == null) {
            return null;
        }
        String text = rawOutput.trim();
        if (text.isEmpty()) {
            return null;
        }
        // 剥离 markdown 代码块
        if (text.startsWith("```")) {
            int firstNewline = text.indexOf('\n');
            if (firstNewline > 0) {
                text = text.substring(firstNewline + 1);
            }
            int lastFence = text.lastIndexOf("```");
            if (lastFence >= 0) {
                text = text.substring(0, lastFence);
            }
            text = text.trim();
        }
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start < 0 || end <= start) {
            return null;
        }
        return text.substring(start, end + 1).trim();
    }

    private String normalizeRiskLevel(String raw) {
        if (raw == null) {
            return null;
        }
        String up = raw.trim().toUpperCase(Locale.ROOT);
        if (ALLOWED_RISK_LEVELS.contains(up)) {
            return up;
        }
        if ("高风险".equals(raw.trim())) {
            return "HIGH";
        }
        if ("中风险".equals(raw.trim())) {
            return "MEDIUM";
        }
        if ("低风险".equals(raw.trim())) {
            return "LOW";
        }
        return null;
    }

    private List<String> readStringArray(JSONObject obj, String field, boolean mustBeNonEmpty, List<String> errors) {
        Object val = obj.get(field);
        if (val == null) {
            if (mustBeNonEmpty) {
                errors.add("字段 " + field + " 缺失且必须为非空字符串数组");
            }
            return new ArrayList<>();
        }
        if (!(val instanceof JSONArray)) {
            errors.add("字段 " + field + " 必须为 JSON 数组");
            return new ArrayList<>();
        }
        JSONArray arr = (JSONArray) val;
        List<String> list = new ArrayList<>();
        for (int i = 0; i < arr.size(); i++) {
            String item = trimOrNull(arr.getString(i));
            if (item != null) {
                list.add(item);
            }
        }
        if (mustBeNonEmpty && list.isEmpty()) {
            errors.add("字段 " + field + " 不能为空数组");
        }
        return list;
    }

    private List<AiCitationDto> readCitations(JSONObject obj, List<String> errors) {
        Object val = obj.get("citations");
        if (val == null) {
            return new ArrayList<>();
        }
        if (!(val instanceof JSONArray)) {
            errors.add("字段 citations 必须为 JSON 数组");
            return new ArrayList<>();
        }
        JSONArray arr = (JSONArray) val;
        List<AiCitationDto> list = new ArrayList<>();
        for (int i = 0; i < arr.size(); i++) {
            JSONObject item = arr.getJSONObject(i);
            if (item == null) {
                continue;
            }
            AiCitationDto c = new AiCitationDto();
            c.setChunkId(item.getInteger("chunkId"));
            c.setDocCode(trimOrNull(item.getString("docCode")));
            c.setTitle(trimOrNull(item.getString("title")));
            c.setSourceName(trimOrNull(item.getString("sourceName")));
            list.add(c);
        }
        return list;
    }

    private String trimOrNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    public static class ParseResult<T> {
        private final boolean valid;
        private final T value;
        private final String errorMessage;

        private ParseResult(boolean valid, T value, String errorMessage) {
            this.valid = valid;
            this.value = value;
            this.errorMessage = errorMessage;
        }

        public static <T> ParseResult<T> success(T value) {
            return new ParseResult<>(true, value, null);
        }

        public static <T> ParseResult<T> failure(String errorMessage) {
            return new ParseResult<>(false, null, errorMessage);
        }

        public boolean isValid() {
            return valid;
        }

        public T getValue() {
            return value;
        }

        public String getErrorMessage() {
            return errorMessage;
        }
    }
}
