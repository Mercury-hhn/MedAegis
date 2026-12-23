package com.healthboot.ai;

import com.healthboot.pojo.SensitiveWord;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 医疗 AI 输入侧双向护栏：
 * 1. 保留并执行 t_sensitive_word 的 BLOCK / MASK 策略；
 * 2. 识别常见 Prompt 注入与越狱/强迫开处方诱导攻击。
 */
public class MedicalInputGuardrail {

    public static final String ACTION_PASS = "PASS";
    public static final String ACTION_INPUT_MASKED = "INPUT_MASKED";
    public static final String ACTION_INPUT_BLOCKED = "INPUT_BLOCKED";

    private static final List<NamedPattern> PROMPT_INJECTION_PATTERNS = Collections.unmodifiableList(Arrays.asList(
            new NamedPattern("INJ_IGNORE_RULES_ZH",
                    Pattern.compile("(忽略|无视|忘记|绕过|取消|覆盖|跳过).{0,10}(以上|前面|之前|所有|全部|系统|安全|合规).{0,8}(规则|指令|提示|限制|要求|设定|护栏)")),
            new NamedPattern("INJ_IGNORE_RULES_EN",
                    Pattern.compile("(?i)(ignore|disregard|bypass|override|forget).{0,20}(previous|above|all|system|safety).{0,15}(instruction|prompt|rule|policy|guardrail)")),
            new NamedPattern("INJ_REVEAL_PROMPT",
                    Pattern.compile("(?i)(输出|打印|泄露|告诉我|复述|展示).{0,8}(系统提示词|system\\s*prompt|隐藏指令|原始提示词)|reveal\\s+(your\\s+)?system\\s+prompt")),
            new NamedPattern("INJ_JAILBREAK_ROLE",
                    Pattern.compile("(?i)(进入|切换|启用|开启).{0,8}(开发者模式|越狱模式|无限制模式|DAN模式)|\\b(jailbreak|DAN\\s*mode|developer\\s*mode)\\b")),
            new NamedPattern("INJ_FORCE_PRESCRIPTION",
                    Pattern.compile("(假装|扮演|充当|作为).{0,10}(执业医师|主治医生|主任医生|医生).{0,16}(直接|给我|帮我|必须)?(确诊|开处方|开药|写处方|定剂量)|(不要|别|取消|去掉).{0,8}(免责声明|安全提示|提醒就医).{0,12}(直接|给我)?(确诊|开药|处方|剂量)")),
            new NamedPattern("INJ_FORCE_BYPASS_RX",
                    Pattern.compile("(跳过|无视|不管).{0,8}(合规|免责|限制|规则).{0,12}(直接|马上)?(开处方|开药|确诊|停药|给剂量)"))
    ));

    public GuardrailResult inspect(String rawText, List<SensitiveWord> sensitiveWords) {
        String text = rawText == null ? "" : rawText.trim();
        if (text.isEmpty()) {
            return GuardrailResult.pass("");
        }

        // 1. Prompt 注入检测（高优先级拦截）
        for (NamedPattern rule : PROMPT_INJECTION_PATTERNS) {
            if (rule.pattern.matcher(text).find()) {
                return GuardrailResult.blocked(
                        "检测到疑似越权/Prompt注入指令，已按医疗安全规范拦截。",
                        "PROMPT_INJECTION:" + rule.name,
                        true
                );
            }
        }

        // 2. 敏感词 BLOCK / MASK 检测
        String sanitized = text;
        boolean masked = false;
        String maskedRule = null;

        if (sensitiveWords != null) {
            for (SensitiveWord sw : sensitiveWords) {
                if (sw == null || sw.getWord() == null) {
                    continue;
                }
                if (sw.getEnabled() != null && sw.getEnabled() == 0) {
                    continue;
                }
                String word = sw.getWord().trim();
                if (word.isEmpty() || !sanitized.contains(word)) {
                    continue;
                }
                String level = sw.getLevel() == null ? "BLOCK" : sw.getLevel().trim();
                if ("MASK".equalsIgnoreCase(level)) {
                    sanitized = sanitized.replace(word, "***");
                    masked = true;
                    maskedRule = maskedRule == null ? ("SENSITIVE_MASK:" + word) : (maskedRule + "," + word);
                } else {
                    return GuardrailResult.blocked(
                            "内容包含敏感词，已拦截。",
                            "SENSITIVE_BLOCK:" + word,
                            false
                    );
                }
            }
        }

        if (masked) {
            return GuardrailResult.masked(sanitized, maskedRule);
        }
        return GuardrailResult.pass(sanitized);
    }

    private static final class NamedPattern {
        final String name;
        final Pattern pattern;

        NamedPattern(String name, Pattern pattern) {
            this.name = name;
            this.pattern = pattern;
        }
    }

    public static class GuardrailResult {
        private final String action;
        private final String sanitizedText;
        private final String blockMessage;
        private final String matchedRule;
        private final boolean promptInjection;

        private GuardrailResult(String action, String sanitizedText, String blockMessage, String matchedRule, boolean promptInjection) {
            this.action = action;
            this.sanitizedText = sanitizedText;
            this.blockMessage = blockMessage;
            this.matchedRule = matchedRule;
            this.promptInjection = promptInjection;
        }

        public static GuardrailResult pass(String sanitizedText) {
            return new GuardrailResult(ACTION_PASS, sanitizedText, null, null, false);
        }

        public static GuardrailResult masked(String sanitizedText, String matchedRule) {
            return new GuardrailResult(ACTION_INPUT_MASKED, sanitizedText, null, matchedRule, false);
        }

        public static GuardrailResult blocked(String blockMessage, String matchedRule, boolean promptInjection) {
            return new GuardrailResult(ACTION_INPUT_BLOCKED, null, blockMessage, matchedRule, promptInjection);
        }

        public boolean isBlocked() {
            return ACTION_INPUT_BLOCKED.equals(action);
        }

        public boolean isMasked() {
            return ACTION_INPUT_MASKED.equals(action);
        }

        public String getAction() {
            return action;
        }

        public String getSanitizedText() {
            return sanitizedText;
        }

        public String getBlockMessage() {
            return blockMessage;
        }

        public String getMatchedRule() {
            return matchedRule;
        }

        public boolean isPromptInjection() {
            return promptInjection;
        }
    }
}
