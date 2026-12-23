package com.healthboot.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.healthboot.dao.AiCallLogDao;
import com.healthboot.dao.PromptTemplateDao;
import com.healthboot.dao.SensitiveWordDao;
import com.healthboot.dto.DoctorScheduleRequest;
import com.healthboot.dto.DoctorScheduleResponse;
import com.healthboot.pojo.AiCallLog;
import com.healthboot.pojo.PromptTemplate;
import com.healthboot.pojo.SensitiveWord;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class AiSchedulingClient {

    private static final String DEFAULT_API_URL = "https://api.deepseek.com/v1/chat/completions";
    private static final String DEFAULT_MODEL = "deepseek-chat";
    private static final int MAX_AUDIT_TEXT = 4000;

    @Autowired(required = false)
    private PromptTemplateDao promptTemplateDao;

    @Autowired(required = false)
    private SensitiveWordDao sensitiveWordDao;

    @Autowired(required = false)
    private AiCallLogDao aiCallLogDao;

    DoctorScheduleResponse call(DoctorScheduleRequest request) throws IOException {
        long start = System.currentTimeMillis();
        String requestText = null;
        int maskedFlag = 0;
        try {
            String apiKey = getEnvOrDefault("DEEPSEEK_API_KEY", "deepseek.api.key", "");
            if (apiKey == null || apiKey.isEmpty()) {
                throw new IllegalStateException("DEEPSEEK_API_KEY not configured");
            }
            HttpURLConnection connection = (HttpURLConnection) new URL(getApiUrl()).openConnection();
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setRequestProperty("Authorization", "Bearer " + apiKey);
            connection.setDoOutput(true);
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(30000);

            JSONObject payload = new JSONObject();
            payload.put("model", getModel());
            payload.put("temperature", 0.3);

            PromptTemplate tpl = getEnabledPrompt("AI_DOCTOR_SCHEDULE");
            String rawPreference = request.getPreference();
            String safePreference = rawPreference == null ? "" : applySensitivePolicy(rawPreference);
            maskedFlag = rawPreference != null && !safePreference.equals(rawPreference) ? 1 : 0;

            Map<String, Object> vars = varsOf(
                    "doctors", JSON.toJSONString(request.getDoctors()),
                    "dates", JSON.toJSONString(request.getDates()),
                    "slotsPerDay", request.getSlotsPerDay(),
                    "department", request.getDepartment() == null ? "" : request.getDepartment(),
                    "preference", safePreference);

            String systemContent = tpl == null
                    ? "你是一名帮助医院排班的智能助手，请根据输入的医生列表和日期给出排班建议，结果以 JSON 数组形式返回，包含 date、slot、doctor 字段。"
                    : applyVars(tpl.getSystemTpl(), vars);

            String userContent = tpl == null ? buildPrompt(request) : applyVars(tpl.getUserTpl(), vars);

            JSONObject systemMsg = new JSONObject();
            systemMsg.put("role", "system");
            systemMsg.put("content", systemContent);

            JSONObject userMsg = new JSONObject();
            userMsg.put("role", "user");
            userMsg.put("content", userContent);

            JSONArray messages = new JSONArray();
            messages.add(systemMsg);
            messages.add(userMsg);
            payload.put("messages", messages);

            requestText = buildRequestText(systemContent, userContent);

            try (OutputStream os = connection.getOutputStream()) {
                os.write(payload.toJSONString().getBytes(StandardCharsets.UTF_8));
            }

            int status = connection.getResponseCode();
            if (status != 200) {
                throw new IOException("Deepseek API response status: " + status + ", body: " + readResponse(connection, true));
            }

            String rawResponse = readResponse(connection, false);
            DoctorScheduleResponse resp = parseResponse(rawResponse);
            writeCallLog("DOCTOR_SCHEDULE", "AI_DOCTOR_SCHEDULE", "SUCCESS", 0, maskedFlag,
                    durationMs(start), requestText, rawResponse, null);
            return resp;
        } catch (Exception ex) {
            writeCallLog("DOCTOR_SCHEDULE", "AI_DOCTOR_SCHEDULE", "FAILED", 0, maskedFlag,
                    durationMs(start), requestText, null, ex.getMessage());
            if (ex instanceof IOException) {
                throw (IOException) ex;
            }
            if (ex instanceof RuntimeException) {
                throw (RuntimeException) ex;
            }
            throw new RuntimeException(ex);
        }
    }

    private String buildPrompt(DoctorScheduleRequest request) {
        StringBuilder builder = new StringBuilder();
        builder.append("医生列表：").append(JSON.toJSONString(request.getDoctors())).append("\n");
        builder.append("排班日期：").append(JSON.toJSONString(request.getDates())).append("\n");
        builder.append("每日班次数：").append(request.getSlotsPerDay()).append("\n");
        if (request.getDepartment() != null) {
            builder.append("科室：").append(request.getDepartment()).append("\n");
        }
        if (request.getPreference() != null) {
            builder.append("偏好：").append(request.getPreference()).append("\n");
        }
        builder.append("请输出 JSON 数组，如 [{\"date\":\"2025-10-24\",\"slot\":\"上午\",\"doctor\":\"张医生\"}]。\n");
        return builder.toString();
    }

    private DoctorScheduleResponse parseResponse(String response) {
        JSONObject root = JSON.parseObject(response);
        JSONArray choices = root.getJSONArray("choices");
        if (choices == null || choices.isEmpty()) {
            throw new IllegalStateException("Deepseek 返回结果为空");
        }
        JSONObject message = choices.getJSONObject(0).getJSONObject("message");
        String content = message.getString("content");
        JSONArray arr = JSON.parseArray(content);
        DoctorScheduleResponse resp = new DoctorScheduleResponse();
        for (int i = 0; i < arr.size(); i++) {
            JSONObject obj = arr.getJSONObject(i);
            resp.getAssignments().add(new DoctorScheduleResponse.Assignment(
                    obj.getString("date"),
                    obj.getString("slot"),
                    obj.getString("doctor")));
        }
        resp.setStrategy("deepseek-ai");
        resp.setMessage("排班由 Deepseek AI 生成");
        return resp;
    }

    private void writeCallLog(String scene,
                              String templateCode,
                              String status,
                              int blocked,
                              int masked,
                              int durationMs,
                              String requestText,
                              String responseText,
                              String errorMessage) {
        if (aiCallLogDao == null) {
            return;
        }
        try {
            AiCallLog log = new AiCallLog();
            log.setScene(scene);
            log.setTemplateCode(templateCode);
            log.setModel(getModel());
            log.setStatus(status);
            log.setBlocked(blocked);
            log.setMasked(masked);
            log.setDurationMs(durationMs);
            log.setRequestChars(safeLength(requestText));
            log.setResponseChars(safeLength(responseText));
            log.setRequestText(limitText(requestText, MAX_AUDIT_TEXT));
            log.setResponseText(limitText(responseText, MAX_AUDIT_TEXT));
            log.setErrorMessage(limitText(errorMessage, 255));
            aiCallLogDao.insert(log);
        } catch (Exception ignored) {
        }
    }

    private int durationMs(long start) {
        long duration = Math.max(0L, System.currentTimeMillis() - start);
        return (int) Math.min(duration, Integer.MAX_VALUE);
    }

    private int safeLength(String s) {
        return s == null ? 0 : s.length();
    }

    private String limitText(String s, int max) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        if (t.length() <= max) {
            return t;
        }
        return t.substring(0, max);
    }

    private String buildRequestText(String systemContent, String userContent) {
        String sys = systemContent == null ? "" : systemContent.trim();
        String usr = userContent == null ? "" : userContent.trim();
        return "SYSTEM:\n" + sys + "\n\nUSER:\n" + usr;
    }

    private String getApiUrl() {
        return getEnvOrDefault("DEEPSEEK_API_BASE_URL", "deepseek.api.base-url", DEFAULT_API_URL);
    }

    private String getModel() {
        return getEnvOrDefault("DEEPSEEK_MODEL", "deepseek.model", DEFAULT_MODEL);
    }

    private String getEnvOrDefault(String envKey, String propertyKey, String defaultValue) {
        return AiRuntimeConfig.get(envKey, propertyKey, defaultValue);
    }

    private String readResponse(HttpURLConnection connection, boolean errorStream) throws IOException {
        java.io.InputStream stream = errorStream ? connection.getErrorStream() : connection.getInputStream();
        if (stream == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }

    private PromptTemplate getEnabledPrompt(String code) {
        if (promptTemplateDao == null || !StringUtils.hasText(code)) {
            return null;
        }
        try {
            PromptTemplate tpl = promptTemplateDao.findByCode(code.trim());
            if (tpl == null) {
                return null;
            }
            if (tpl.getEnabled() != null && tpl.getEnabled() == 0) {
                return null;
            }
            if (!StringUtils.hasText(tpl.getSystemTpl()) || !StringUtils.hasText(tpl.getUserTpl())) {
                return null;
            }
            return tpl;
        } catch (Exception ignored) {
            return null;
        }
    }

    private String applySensitivePolicy(String text) {
        String s = text == null ? "" : text;
        if (sensitiveWordDao == null || s.isEmpty()) {
            return s;
        }
        try {
            for (SensitiveWord w : sensitiveWordDao.findAllEnabled()) {
                if (w == null || !StringUtils.hasText(w.getWord())) {
                    continue;
                }
                String word = w.getWord().trim();
                if (word.isEmpty() || !s.contains(word)) {
                    continue;
                }
                String level = w.getLevel() == null ? "BLOCK" : w.getLevel().trim();
                if ("MASK".equalsIgnoreCase(level)) {
                    s = s.replace(word, "***");
                } else {
                    return "***";
                }
            }
        } catch (Exception ignored) {
        }
        return s;
    }

    private String applyVars(String tpl, Map<String, Object> vars) {
        String s = tpl == null ? "" : tpl;
        if (vars == null || vars.isEmpty()) {
            return s;
        }
        String out = s;
        for (Map.Entry<String, Object> entry : vars.entrySet()) {
            String k = entry.getKey();
            if (!StringUtils.hasText(k)) {
                continue;
            }
            String placeholder = "${" + k.trim() + "}";
            String v = entry.getValue() == null ? "" : String.valueOf(entry.getValue());
            out = out.replace(placeholder, v);
        }
        return out;
    }

    private Map<String, Object> varsOf(Object... kv) {
        Map<String, Object> vars = new HashMap<>();
        if (kv == null) {
            return vars;
        }
        for (int i = 0; i + 1 < kv.length; i += 2) {
            Object k = kv[i];
            Object v = kv[i + 1];
            if (k == null) {
                continue;
            }
            String key = String.valueOf(k).trim();
            if (key.isEmpty()) {
                continue;
            }
            vars.put(key, v == null ? "" : v);
        }
        return vars;
    }
}
