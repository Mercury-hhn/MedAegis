package com.healthboot.service.impl;

import com.healthboot.dao.MemberMessageDao;
import com.healthboot.dao.MessageSendLogDao;
import com.healthboot.dao.MessageTemplateDao;
import com.healthboot.pojo.MemberMessage;
import com.healthboot.pojo.MessageSendLog;
import com.healthboot.pojo.MessageTemplate;
import com.healthboot.utils.SMSUtils;
import org.apache.commons.mail.DefaultAuthenticator;
import org.apache.commons.mail.HtmlEmail;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A9: 统一站内消息/邮件发送，并写入发送日志。
 * <p>
 * 注意：该类用于“尽量不影响主业务”的增强，内部异常默认吞掉（避免因日志/邮件失败影响下单等主流程）。
 * 后台重发入口会抛出异常以便提示。
 */
@Component
public class NotificationSender {

    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\$\\{([^}]+)}");
    private static final Pattern VAR_KEY_PATTERN = Pattern.compile("^[A-Za-z0-9_]{1,32}$");

    @Autowired(required = false)
    private MemberMessageDao memberMessageDao;

    @Autowired(required = false)
    private MessageTemplateDao messageTemplateDao;

    @Autowired(required = false)
    private MessageSendLogDao messageSendLogDao;

    public void sendInAppTemplate(Integer memberId,
                                  String templateCode,
                                  Map<String, Object> variables,
                                  String defaultCategory,
                                  String defaultTitle,
                                  String defaultContent,
                                  String linkType,
                                  Integer linkId,
                                  String linkUrl) {
        if (memberId == null || memberMessageDao == null) {
            return;
        }

        Rendered rendered = render(templateCode, "IN_APP", variables, defaultCategory, defaultTitle, defaultContent);
        Integer logId = null;
        try {
            logId = createSendLog(templateCode, "IN_APP", memberId, null, rendered.category, linkType, linkId, linkUrl, rendered.title, rendered.content);
        } catch (Exception ignored) {
        }

        try {
            MemberMessage message = new MemberMessage();
            message.setMemberId(memberId);
            message.setCategory(rendered.category);
            message.setTitle(rendered.title);
            message.setContent(rendered.content);
            message.setLinkType(linkType);
            message.setLinkId(linkId);
            message.setLinkUrl(linkUrl);
            message.setIsRead(0);
            message.setReadTime(null);
            memberMessageDao.insert(message);
            markLogSuccess(logId);
        } catch (Exception ex) {
            markLogFailed(logId, ex);
        }
    }

    @Async("notificationExecutor")
    public void sendEmailTemplate(String recipientEmail,
                                  Integer memberId,
                                  String templateCode,
                                  Map<String, Object> variables,
                                  String defaultTitle,
                                  String defaultContent) {
        String email = recipientEmail == null ? "" : recipientEmail.trim();
        if (email.isEmpty() || !email.contains("@")) {
            return;
        }

        Rendered rendered = render(templateCode, "EMAIL", variables, "SYSTEM", defaultTitle, defaultContent);
        Integer logId = null;
        try {
            logId = createSendLog(templateCode, "EMAIL", memberId, email, rendered.category, null, null, null, rendered.title, rendered.content);
        } catch (Exception ignored) {
        }

        try {
            sendHtmlEmail(email, rendered.title, rendered.content);
            markLogSuccess(logId);
        } catch (Exception ex) {
            markLogFailed(logId, ex);
        }
    }

    @Async("notificationExecutor")
    public void sendSmsTemplate(String phoneNumber,
                                Integer memberId,
                                String templateCode,
                                Map<String, Object> variables,
                                String defaultContent) {
        String phone = phoneNumber == null ? "" : phoneNumber.trim();
        if (!isValidPhone(phone)) {
            return;
        }

        MessageTemplate tpl = null;
        try {
            if (messageTemplateDao != null && StringUtils.hasText(templateCode)) {
                tpl = messageTemplateDao.findByCode(templateCode.trim());
            }
        } catch (Exception ignored) {
        }
        String channel = tpl == null ? "" : safeText(tpl.getChannel(), "");
        boolean enabled = tpl != null && (tpl.getEnabled() == null || tpl.getEnabled() == 1);
        boolean channelMatch = channel.isEmpty()
                || channel.equalsIgnoreCase("SMS")
                || channel.equalsIgnoreCase("ALL");
        boolean useTpl = tpl != null && enabled && channelMatch;

        String category = useTpl ? safeText(tpl.getCategory(), "SYSTEM") : "SYSTEM";
        String titleTpl = useTpl ? safeText(tpl.getTitleTpl(), "短信通知") : "短信通知";
        String contentTpl = useTpl ? safeText(tpl.getContentTpl(), defaultContent) : defaultContent;

        Map<String, Object> vars = variables == null ? new HashMap<>() : variables;
        String title = applyVars(titleTpl, vars);
        String content = applyVars(contentTpl, vars);

        String smsTemplateCode = resolveSmsTemplateCode(templateCode, tpl);
        if (!StringUtils.hasText(smsTemplateCode)) {
            return;
        }
        String templateParamJson = buildSmsTemplateParamJson(tpl, vars);

        Integer logId = null;
        try {
            // content 字段存短信模板参数（便于重试），title 存摘要
            logId = createSendLog(templateCode, "SMS", memberId, phone, category, null, null, null, title, templateParamJson);
        } catch (Exception ignored) {
        }

        try {
            SMSUtils.sendShortMessageJson(smsTemplateCode, phone, templateParamJson);
            markLogSuccess(logId);
        } catch (Exception ex) {
            markLogFailed(logId, ex);
        }
    }

    public void retryEmailSendLog(Integer logId) {
        if (logId == null || messageSendLogDao == null) {
            throw new IllegalArgumentException("logId不能为空");
        }
        MessageSendLog log = messageSendLogDao.findById(logId);
        if (log == null) {
            throw new IllegalArgumentException("发送记录不存在");
        }
        if ("SUCCESS".equalsIgnoreCase(log.getStatus())) {
            return;
        }
        if (!"EMAIL".equalsIgnoreCase(log.getChannel())) {
            throw new IllegalArgumentException("仅支持重发邮件渠道");
        }
        if (!StringUtils.hasText(log.getRecipient())) {
            throw new IllegalArgumentException("收件人为空，无法重发");
        }
        int retryCount = log.getRetryCount() == null ? 0 : log.getRetryCount();
        Date now = new Date();
        try {
            sendHtmlEmail(log.getRecipient(), safeText(log.getTitle(), "通知"), safeText(log.getContent(), ""));
            messageSendLogDao.updateAfterSend(logId, "SUCCESS", "", retryCount + 1, now);
        } catch (Exception ex) {
            messageSendLogDao.updateAfterSend(logId, "FAILED", trimReason(ex), retryCount + 1, now);
            throw new RuntimeException("重发失败：" + trimReason(ex), ex);
        }
    }

    public void retrySmsSendLog(Integer logId) {
        if (logId == null || messageSendLogDao == null) {
            throw new IllegalArgumentException("logId不能为空");
        }
        MessageSendLog log = messageSendLogDao.findById(logId);
        if (log == null) {
            throw new IllegalArgumentException("发送记录不存在");
        }
        if ("SUCCESS".equalsIgnoreCase(log.getStatus())) {
            return;
        }
        if (!"SMS".equalsIgnoreCase(log.getChannel())) {
            throw new IllegalArgumentException("仅支持重发短信渠道");
        }
        if (!StringUtils.hasText(log.getRecipient())) {
            throw new IllegalArgumentException("接收手机号为空，无法重发");
        }
        String phone = log.getRecipient().trim();
        if (!isValidPhone(phone)) {
            throw new IllegalArgumentException("接收手机号不合法，无法重发");
        }

        String smsTemplateCode = resolveSmsTemplateCode(log.getTemplateCode(), null);
        if (!StringUtils.hasText(smsTemplateCode)) {
            // 尝试从模板配置读取
            try {
                if (messageTemplateDao != null && StringUtils.hasText(log.getTemplateCode())) {
                    MessageTemplate tpl = messageTemplateDao.findByCode(log.getTemplateCode().trim());
                    smsTemplateCode = resolveSmsTemplateCode(log.getTemplateCode(), tpl);
                }
            } catch (Exception ignored) {
            }
        }
        if (!StringUtils.hasText(smsTemplateCode)) {
            throw new IllegalArgumentException("短信模板编码未配置");
        }

        int retryCount = log.getRetryCount() == null ? 0 : log.getRetryCount();
        Date now = new Date();
        try {
            String templateParamJson = safeText(log.getContent(), "{}");
            SMSUtils.sendShortMessageJson(smsTemplateCode, phone, templateParamJson);
            messageSendLogDao.updateAfterSend(logId, "SUCCESS", "", retryCount + 1, now);
        } catch (Exception ex) {
            messageSendLogDao.updateAfterSend(logId, "FAILED", trimReason(ex), retryCount + 1, now);
            throw new RuntimeException("重发失败：" + trimReason(ex), ex);
        }
    }

    private Rendered render(String templateCode,
                            String wantChannel,
                            Map<String, Object> variables,
                            String defaultCategory,
                            String defaultTitle,
                            String defaultContent) {
        MessageTemplate tpl = null;
        try {
            if (messageTemplateDao != null && StringUtils.hasText(templateCode)) {
                tpl = messageTemplateDao.findByCode(templateCode.trim());
            }
        } catch (Exception ignored) {
        }

        // 无模板配置时走默认文案，不能让 channel 为 null 并打断站内消息兜底链路。
        String channel = tpl == null ? "" : safeText(tpl.getChannel(), "");
        boolean enabled = tpl != null && (tpl.getEnabled() == null || tpl.getEnabled() == 1);
        boolean channelMatch = channel.isEmpty()
                || channel.equalsIgnoreCase(wantChannel)
                || channel.equalsIgnoreCase("ALL")
                || (channel.equalsIgnoreCase("BOTH")
                    && ("IN_APP".equalsIgnoreCase(wantChannel) || "EMAIL".equalsIgnoreCase(wantChannel)));
        boolean useTpl = tpl != null && enabled && channelMatch;

        String category = useTpl ? safeText(tpl.getCategory(), defaultCategory) : defaultCategory;
        String titleTpl = useTpl ? safeText(tpl.getTitleTpl(), defaultTitle) : defaultTitle;
        String contentTpl = useTpl ? safeText(tpl.getContentTpl(), defaultContent) : defaultContent;

        Map<String, Object> vars = variables == null ? new HashMap<>() : variables;
        String title = applyVars(titleTpl, vars);
        String content = applyVars(contentTpl, vars);
        return new Rendered(safeText(category, "SYSTEM"), safeText(title, "通知"), safeText(content, ""));
    }

    private String applyVars(String tpl, Map<String, Object> variables) {
        String s = tpl == null ? "" : tpl;
        if (variables == null || variables.isEmpty()) {
            return s.replaceAll("\\$\\{[^}]+}", "");
        }
        String out = s;
        for (Map.Entry<String, Object> entry : variables.entrySet()) {
            String k = entry.getKey();
            if (k == null || k.trim().isEmpty()) {
                continue;
            }
            String placeholder = "${" + k.trim() + "}";
            String v = entry.getValue() == null ? "" : String.valueOf(entry.getValue());
            out = out.replace(placeholder, v);
        }
        // 清理未被替换的占位符，避免出现 ${xxx}
        return out.replaceAll("\\$\\{[^}]+}", "");
    }

    private String resolveSmsTemplateCode(String templateCode, MessageTemplate tpl) {
        if (tpl != null && StringUtils.hasText(tpl.getSmsTemplateCode())) {
            return tpl.getSmsTemplateCode().trim();
        }
        if (StringUtils.hasText(templateCode)) {
            String code = templateCode.trim();
            if (code.toUpperCase().startsWith("SMS_")) {
                return code;
            }
        }
        return "";
    }

    private String buildSmsTemplateParamJson(MessageTemplate tpl, Map<String, Object> variables) {
        Set<String> keys = new HashSet<>();
        if (tpl != null) {
            keys.addAll(extractPlaceholders(tpl.getTitleTpl()));
            keys.addAll(extractPlaceholders(tpl.getContentTpl()));
        }
        if (keys.isEmpty() && variables != null && !variables.isEmpty()) {
            for (String k : variables.keySet()) {
                if (k == null) {
                    continue;
                }
                String key = k.trim();
                if (VAR_KEY_PATTERN.matcher(key).matches()) {
                    keys.add(key);
                }
            }
        }
        if (keys.isEmpty()) {
            return "{}";
        }
        StringBuilder sb = new StringBuilder();
        sb.append('{');
        boolean first = true;
        for (String k : keys) {
            if (!VAR_KEY_PATTERN.matcher(k).matches()) {
                continue;
            }
            Object v0 = variables == null ? null : variables.get(k);
            String v = v0 == null ? "" : String.valueOf(v0);
            v = v.length() > 120 ? v.substring(0, 120) : v;
            if (!first) {
                sb.append(',');
            }
            first = false;
            sb.append('"').append(escapeJson(k)).append('"').append(':');
            sb.append('"').append(escapeJson(v)).append('"');
        }
        sb.append('}');
        return sb.toString();
    }

    private Set<String> extractPlaceholders(String tpl) {
        Set<String> keys = new HashSet<>();
        if (!StringUtils.hasText(tpl)) {
            return keys;
        }
        Matcher matcher = PLACEHOLDER_PATTERN.matcher(tpl);
        while (matcher.find()) {
            String key = matcher.group(1);
            if (key == null) {
                continue;
            }
            String k = key.trim();
            if (VAR_KEY_PATTERN.matcher(k).matches()) {
                keys.add(k);
            }
            if (keys.size() > 30) {
                break;
            }
        }
        return keys;
    }

    private boolean isValidPhone(String phone) {
        if (!StringUtils.hasText(phone)) {
            return false;
        }
        String p = phone.trim();
        if (p.length() < 6 || p.length() > 20) {
            return false;
        }
        for (int i = 0; i < p.length(); i++) {
            char c = p.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
        }
        return true;
    }

    private String escapeJson(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(text.length() + 16);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    sb.append(c);
            }
        }
        return sb.toString();
    }

    private Integer createSendLog(String templateCode,
                                 String channel,
                                 Integer memberId,
                                 String recipient,
                                 String category,
                                 String linkType,
                                 Integer linkId,
                                 String linkUrl,
                                 String title,
                                 String content) {
        if (messageSendLogDao == null) {
            return null;
        }
        MessageSendLog log = new MessageSendLog();
        log.setTemplateCode(StringUtils.hasText(templateCode) ? templateCode.trim() : null);
        log.setChannel(channel);
        log.setMemberId(memberId);
        log.setRecipient(recipient);
        log.setCategory(StringUtils.hasText(category) ? category.trim() : "");
        log.setLinkType(linkType);
        log.setLinkId(linkId);
        log.setLinkUrl(linkUrl);
        log.setTitle(title);
        log.setContent(content);
        log.setStatus("PENDING");
        log.setFailReason("");
        log.setRetryCount(0);
        log.setLastRetryTime(null);
        messageSendLogDao.insert(log);
        return log.getId();
    }

    private void markLogSuccess(Integer logId) {
        if (logId == null || messageSendLogDao == null) {
            return;
        }
        try {
            messageSendLogDao.updateAfterSend(logId, "SUCCESS", "", 0, null);
        } catch (Exception ignored) {
        }
    }

    private void markLogFailed(Integer logId, Exception ex) {
        if (logId == null || messageSendLogDao == null) {
            return;
        }
        try {
            messageSendLogDao.updateAfterSend(logId, "FAILED", trimReason(ex), 0, new Date());
        } catch (Exception ignored) {
        }
    }

    private void sendHtmlEmail(String addr, String subject, String htmlMsg) throws Exception {
        String host = safeText(System.getenv("HEALTH_MAIL_HOST"), "");
        String username = safeText(System.getenv("HEALTH_MAIL_USERNAME"), "");
        String password = safeText(System.getenv("HEALTH_MAIL_PASSWORD"), "");
        String fromName = safeText(System.getenv("HEALTH_MAIL_FROMNAME"), "体检预约与报告管理系统");
        String portText = safeText(System.getenv("HEALTH_MAIL_PORT"), "587");
        String sslProtocols = safeText(System.getenv("HEALTH_MAIL_SSL_PROTOCOLS"), "TLSv1.2");
        int port;
        try {
            port = Integer.parseInt(portText);
        } catch (Exception ignored) {
            port = 587;
        }

        if (!StringUtils.hasText(host) || !StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            throw new IllegalStateException("邮件未配置：请设置 HEALTH_MAIL_HOST/HEALTH_MAIL_USERNAME/HEALTH_MAIL_PASSWORD");
        }

        HtmlEmail email = new HtmlEmail();
        email.setHostName(host);
        email.setSmtpPort(port);
        email.setAuthenticator(new DefaultAuthenticator(username, password));
        email.setStartTLSEnabled(true);
        email.getMailSession().getProperties().put("mail.smtp.ssl.protocols", sslProtocols);

        email.addTo(addr, "receiver");
        email.setFrom(username, fromName);
        email.setSubject(safeText(subject, "通知"));
        email.setHtmlMsg(safeText(htmlMsg, ""));
        email.setCharset("UTF-8");
        email.send();
    }

    private String trimReason(Exception ex) {
        String msg = ex == null ? "" : safeText(ex.getMessage(), ex.getClass().getSimpleName());
        if (msg.length() > 240) {
            msg = msg.substring(0, 240);
        }
        return msg;
    }

    private String safeText(String s, String defaultValue) {
        if (!StringUtils.hasText(s)) {
            return defaultValue;
        }
        String t = s.trim();
        return t.isEmpty() ? defaultValue : t;
    }

    private static class Rendered {
        private final String category;
        private final String title;
        private final String content;

        private Rendered(String category, String title, String content) {
            this.category = category;
            this.title = title;
            this.content = content;
        }
    }
}

