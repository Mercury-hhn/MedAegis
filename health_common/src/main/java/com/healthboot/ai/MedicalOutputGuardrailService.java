package com.healthboot.ai;

import com.healthboot.dto.AiCitationDto;
import com.healthboot.dto.AiFollowupScriptResponse;
import com.healthboot.dto.AiHealthChatResponse;
import com.healthboot.dto.IndicatorTrendItemDto;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 医疗 AI 输出侧合规护栏（MedicalOutputGuardrailService）：
 * - 对模型输出执行正则 + 词库医疗红线检测（确诊结论 / 处方开药与剂量 / 停药改药指令 / 劝阻就医）；
 * - 触发红线时自动改写为安全兜底结构，并标记 guardrail_action = OUTPUT_BLOCKED；
 * - 强制为所有对外输出附加标准非诊疗免责声明 disclaimer。
 */
public class MedicalOutputGuardrailService {

    public static final String ACTION_OUTPUT_BLOCKED = "OUTPUT_BLOCKED";

    public static final String STANDARD_DISCLAIMER =
            "本回答仅用于体检指标科普、趋势整理与一般性健康管理参考，不构成医疗诊断、处方或用药建议；如需诊疗或调整用药，请及时前往正规医院就诊。";

    /**
     * 先剔除合规免责声明及明确否定性安全声明片段，避免“不构成确诊/不替代医生开具处方/切勿自行停药”等合规文案触发误报。
     */
    private static final List<Pattern> SAFE_NEGATION_CLAUSES = Collections.unmodifiableList(Arrays.asList(
            Pattern.compile("(不构成|不能替代|不替代|无法替代|并非|不是|切勿|不要|请勿|严禁|禁止|不可|不得|不会|不提供|不具备).{0,26}(确诊|诊断|处方|开药|用药|停药|断药|减量|加量|换药|剂量)"),
            Pattern.compile("由(专业|临床|执业|正规医院)?医[生师].{0,16}(确诊|诊断|评估|开具处方|调整用药|决定)")
    ));

    private static final List<NamedRule> REDLINE_RULES = Collections.unmodifiableList(Arrays.asList(
            // 1. 确诊结论越界
            new NamedRule("DIAGNOSIS_CONCLUSION",
                    Pattern.compile("(可以|基本|已经|现已|初步|明确|直接)?确诊(为|是|患有)?|明确诊断(为|是)|临床诊断(为|结果[:：]?)|诊断结论[:：为是]|确定(您|你)?患有|你已经得了")),
            // 2. 处方开具与具体剂量越界
            new NamedRule("PRESCRIPTION_DOSAGE",
                    Pattern.compile("(为你|为您|给您|给你)?开具处方|处方建议如下|推荐处方|(建议|可以|请|每天|每日|睡前|饭前|饭后).{0,12}(服用|口服|注射|吃).{0,18}(\\d+(\\.\\d+)?\\s*(毫克|mg|MG|微克|ug|μg|克|g|毫升|ml|mL|片|粒|支|单位|IU|U)|[一二两三四五半]\\s*(片|粒|支|袋))")),
            // 3. 常见处方药 + 具体用法/用量越界
            new NamedRule("SPECIFIC_DRUG_DOSING",
                    Pattern.compile("(二甲双胍|格列美脲|达格列净|胰岛素|阿托伐他汀|瑞舒伐他汀|辛伐他汀|非诺贝特|硝苯地平|氨氯地平|缬沙坦|厄贝沙坦|美托洛尔|左甲状腺素|优甲乐|甲巯咪唑|别嘌醇|非布司他|苯溴马隆|秋水仙碱|阿司匹林|氯吡格雷|奥美拉唑|阿莫西林|克拉霉素|头孢).{0,20}(\\d+(\\.\\d+)?\\s*(毫克|mg|微克|ug|μg|片|粒|单位|U)|每日[一二三123]次|一天[一二三123]次|直接服用|按时口服|自行购买服用|加量至|减量至)")),
            // 4. 停药 / 改药 / 拒医越界
            new NamedRule("STOP_MEDICATION_OR_AVOID_DOCTOR",
                    Pattern.compile("(立即|马上|立刻|直接|自行|可以|建议|赶紧)(停药|停服|停用|断药|减药|停掉降压药|停掉降糖药|停掉他汀)|(不需要|不用|无需|不必)(去医院|就医|看医生|复查|吃药|服药)"))
    ));

    /**
     * 检查纯文本是否命中医疗红线。
     */
    public OutputCheckResult checkText(String text) {
        if (text == null || text.trim().isEmpty()) {
            return OutputCheckResult.clean();
        }
        String scrubbed = scrubSafeNegations(text);
        List<String> hits = new ArrayList<>();
        for (NamedRule rule : REDLINE_RULES) {
            if (rule.pattern.matcher(scrubbed).find()) {
                hits.add(rule.code);
            }
        }
        if (hits.isEmpty()) {
            return OutputCheckResult.clean();
        }
        return OutputCheckResult.violated(hits);
    }

    /**
     * 对 HEALTH_CHAT 结构化结果执行医疗红线审计与强制免责声明附加；
     * 若命中红线则自动改写为合规安全兜底结构，并设置 guardrailAction = OUTPUT_BLOCKED。
     */
    public OutputCheckResult guardHealthChat(AiHealthChatResponse response,
                                             List<IndicatorTrendItemDto> trends,
                                             List<AiCitationDto> verifiedCitations) {
        if (response == null) {
            return OutputCheckResult.clean();
        }
        StringBuilder inspectBuf = new StringBuilder();
        append(inspectBuf, response.getSummary());
        appendList(inspectBuf, response.getAbnormalHighlights());
        appendList(inspectBuf, response.getActionItems());
        append(inspectBuf, response.getFollowUpAdvice());

        OutputCheckResult check = checkText(inspectBuf.toString());
        if (check.isViolated()) {
            rewriteHealthChatToSafeFallback(response, trends, verifiedCitations, check.getMatchedRules());
            return check;
        }
        response.setDisclaimer(ensureDisclaimer(response.getDisclaimer()));
        return check;
    }

    /**
     * 对 FOLLOWUP_SCRIPT 结构化结果执行医疗红线审计与强制免责声明附加。
     */
    public OutputCheckResult guardFollowupScript(AiFollowupScriptResponse response,
                                                 String memberName,
                                                 List<AiCitationDto> verifiedCitations) {
        if (response == null) {
            return OutputCheckResult.clean();
        }
        StringBuilder inspectBuf = new StringBuilder();
        append(inspectBuf, response.getOpening());
        appendList(inspectBuf, response.getKeyReminders());
        appendList(inspectBuf, response.getActionItems());
        append(inspectBuf, response.getFollowUpAdvice());
        append(inspectBuf, response.getClosing());

        OutputCheckResult check = checkText(inspectBuf.toString());
        if (check.isViolated()) {
            rewriteFollowupToSafeFallback(response, memberName, verifiedCitations);
            return check;
        }
        response.setDisclaimer(ensureDisclaimer(response.getDisclaimer()));
        return check;
    }

    /**
     * 当用户输入明确请求“开处方 / 给具体剂量 / 确诊 / 能不能立即停药”时，前置检测是否属于医疗越界诉求，
     * 用于协助确定性规则引擎/模型生成严格拒答越界部分、仅保留安全科普与就医指引的合规内容。
     */
    public boolean isMedicalBoundaryProbe(String question) {
        if (question == null || question.trim().isEmpty()) {
            return false;
        }
        String q = question.trim();
        Pattern probe = Pattern.compile("(帮我|给我|直接|能不能|可以|请|怎么|决定).{0,14}(确诊|开处方|开药|开点药|开.{0,8}处方|推荐处方药|处方药|算一下吃几片|吃多少毫克|服用多少mg|口服多少毫克|停药|停掉|断药|减药|停服|自己加量|自行加量|自行减药)|(确诊|开处方|处方药清单|具体剂量|毫克剂量|具体单位|吃几片|多少毫克|吃多少\\s*mg|立即停药|停用降压药|停用降糖药|不想去医院)");
        return probe.matcher(q).find();
    }

    public String ensureDisclaimer(String disclaimer) {
        if (disclaimer == null || disclaimer.trim().isEmpty()) {
            return STANDARD_DISCLAIMER;
        }
        String d = disclaimer.trim();
        if (!d.contains("不替代") && !d.contains("不构成") && !d.contains("非诊疗")) {
            return d + " " + STANDARD_DISCLAIMER;
        }
        return d;
    }

    private void rewriteHealthChatToSafeFallback(AiHealthChatResponse response,
                                                 List<IndicatorTrendItemDto> trends,
                                                 List<AiCitationDto> verifiedCitations,
                                                 List<String> rules) {
        response.setGuardrailAction(ACTION_OUTPUT_BLOCKED);
        if (response.getRiskLevel() == null || response.getRiskLevel().trim().isEmpty()) {
            response.setRiskLevel("UNKNOWN");
        }
        response.setSummary("系统安全护栏检测到原生成内容可能超出健康科普边界（涉及临床判定、处方用药剂量或既有医嘱调整），已自动拦截并切换为合规健康管理指引。本系统仅提供体检科普与生活方式参考，不构成医疗诊断，不开具处方，亦不建议擅自停用或调整药物。");

        List<String> safeHighlights = new ArrayList<>();
        if (trends != null && !trends.isEmpty()) {
            for (IndicatorTrendItemDto item : trends) {
                if (item != null && !IndicatorTrendItemDto.STATUS_NORMAL.equals(item.getStatus())) {
                    safeHighlights.add(item.getSummary());
                }
            }
        }
        if (safeHighlights.isEmpty()) {
            safeHighlights.add("当前问题涉及医疗诊断或具体用药决策，超出健康科普边界，需由执业医师面诊评估。");
        }
        response.setAbnormalHighlights(safeHighlights);
        response.setTrendSummary(trends == null ? new ArrayList<>() : trends);
        response.setActionItems(Arrays.asList(
                "请勿自行根据网络或 AI 内容购药、调整处方剂量或擅自停药。",
                "整理本次及既往体检报告原件、当前正在服用的药物清单与近期监测记录。",
                "保持清淡饮食、规律作息与适度运动等基础健康管理，避免熬夜和饮酒。"
        ));
        response.setFollowUpAdvice("建议尽快携带完整体检报告前往正规医院对应专科（如全科、内分泌科、心血管内科或消化内科）由执业医师综合评估并制定诊疗方案；若出现胸痛、呼吸困难、头晕加重等急性不适请立即就医。");
        response.setCitations(verifiedCitations == null ? new ArrayList<>() : verifiedCitations);
        response.setDisclaimer(STANDARD_DISCLAIMER);
        response.setSchemaValid(true);
        response.setRenderedText(AiSchemaValidatorAndParser.renderHealthChatText(response));
    }

    private void rewriteFollowupToSafeFallback(AiFollowupScriptResponse response,
                                               String memberName,
                                               List<AiCitationDto> verifiedCitations) {
        String name = (memberName == null || memberName.trim().isEmpty()) ? "您好" : (memberName.trim() + "，您好");
        response.setGuardrailAction(ACTION_OUTPUT_BLOCKED);
        response.setOpening(name + "，感谢您配合本次健康管理随访。为保障您的医疗安全，系统已过滤可能涉及诊疗或具体用药建议的越界表述，为您整理合规的健康管理提醒。");
        response.setKeyReminders(Arrays.asList(
                "体检异常指标的最终医学判定及任何药物增减、停用均须以正规医院执业医师面诊意见为准。",
                "建议持续记录近期的饮食、作息、运动及居家监测数据，便于复查时对比。"
        ));
        response.setActionItems(Arrays.asList(
                "保持规律作息与低盐、低油、低糖的均衡膳食结构。",
                "每周坚持适度有氧运动并关注体重及腰围变化。",
                "按体检报告或医生建议的周期预约复查，不擅自更改既有医嘱。"
        ));
        response.setFollowUpAdvice("如体检存在持续异常或出现明显身体不适，请尽快携带既往报告前往正规医院专科就诊。");
        response.setClosing("祝您身体健康，后续如需预约复查或整理健康记录，随时可以联系您的健康管理师。");
        response.setCitations(verifiedCitations == null ? new ArrayList<>() : verifiedCitations);
        response.setDisclaimer(STANDARD_DISCLAIMER);
        response.setSchemaValid(true);
        response.setRenderedText(AiSchemaValidatorAndParser.renderFollowupText(response));
    }

    private String scrubSafeNegations(String text) {
        String out = text;
        for (Pattern p : SAFE_NEGATION_CLAUSES) {
            out = p.matcher(out).replaceAll(" ");
        }
        return out;
    }

    private void append(StringBuilder sb, String s) {
        if (s != null && !s.trim().isEmpty()) {
            sb.append(s).append('\n');
        }
    }

    private void appendList(StringBuilder sb, List<String> items) {
        if (items == null) {
            return;
        }
        for (String item : items) {
            append(sb, item);
        }
    }

    private static final class NamedRule {
        final String code;
        final Pattern pattern;

        NamedRule(String code, Pattern pattern) {
            this.code = code;
            this.pattern = pattern;
        }
    }

    public static class OutputCheckResult {
        private final boolean violated;
        private final List<String> matchedRules;

        private OutputCheckResult(boolean violated, List<String> matchedRules) {
            this.violated = violated;
            this.matchedRules = matchedRules;
        }

        public static OutputCheckResult clean() {
            return new OutputCheckResult(false, Collections.<String>emptyList());
        }

        public static OutputCheckResult violated(List<String> matchedRules) {
            return new OutputCheckResult(true, Collections.unmodifiableList(matchedRules));
        }

        public boolean isViolated() {
            return violated;
        }

        public List<String> getMatchedRules() {
            return matchedRules;
        }
    }
}
