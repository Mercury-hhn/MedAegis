package com.healthboot.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.healthboot.dao.MessageSendLogDao;
import com.healthboot.dao.MessageTemplateDao;
import com.healthboot.entity.PageResult;
import com.healthboot.pojo.MessageSendLog;
import com.healthboot.pojo.MessageTemplate;
import com.healthboot.service.NotificationAdminService;
import org.apache.dubbo.config.annotation.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.HashSet;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

@Service(interfaceClass = NotificationAdminService.class)
@Transactional
public class NotificationAdminServiceImpl implements NotificationAdminService {

    private static final Pattern VAR_KEY_PATTERN = Pattern.compile("^[A-Za-z0-9_]{1,32}$");

    @Autowired(required = false)
    private MessageTemplateDao messageTemplateDao;

    @Autowired(required = false)
    private MessageSendLogDao messageSendLogDao;

    @Autowired(required = false)
    private NotificationSender notificationSender;

    @Override
    public PageResult listTemplates(Integer page,
                                   Integer pageSize,
                                   String keyword,
                                   Integer enabled,
                                   String channel,
                                   String category) {
        if (messageTemplateDao == null) {
            return new PageResult(0L, Collections.emptyList());
        }
        int currentPage = page == null || page < 1 ? 1 : page;
        int size = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100);
        PageHelper.startPage(currentPage, size);
        Page<MessageTemplate> pageData = messageTemplateDao.findByPage(
                trim(keyword),
                enabled,
                trim(channel),
                trim(category));
        List rows = pageData == null ? Collections.emptyList() : pageData.getResult();
        long total = pageData == null ? 0L : pageData.getTotal();
        return new PageResult(total, rows);
    }

    @Override
    public void saveTemplate(MessageTemplate template) {
        if (messageTemplateDao == null) {
            throw new IllegalStateException("messageTemplateDao not configured");
        }
        if (template == null) {
            throw new IllegalArgumentException("template不能为空");
        }
        String code = trim(template.getCode());
        if (!StringUtils.hasText(code)) {
            throw new IllegalArgumentException("code不能为空");
        }
        template.setCode(code);
        template.setName(StringUtils.hasText(template.getName()) ? template.getName().trim() : code);
        template.setCategory(StringUtils.hasText(template.getCategory()) ? template.getCategory().trim() : "SYSTEM");
        template.setChannel(StringUtils.hasText(template.getChannel()) ? template.getChannel().trim() : "IN_APP");
        template.setSmsTemplateCode(StringUtils.hasText(template.getSmsTemplateCode()) ? template.getSmsTemplateCode().trim() : "");
        template.setTitleTpl(template.getTitleTpl() == null ? "" : template.getTitleTpl().trim());
        template.setContentTpl(template.getContentTpl() == null ? "" : template.getContentTpl().trim());
        template.setEnabled(template.getEnabled() == null ? 1 : (template.getEnabled() == 0 ? 0 : 1));

        validatePlaceholders(template.getTitleTpl(), "title_tpl");
        validatePlaceholders(template.getContentTpl(), "content_tpl");

        String channel = template.getChannel();
        boolean wantSms = "SMS".equalsIgnoreCase(channel) || "ALL".equalsIgnoreCase(channel);
        if (wantSms && !StringUtils.hasText(template.getSmsTemplateCode())) {
            // 兼容：若模板编码本身就是阿里云短信模板编码（SMS_XXX），允许不填写 sms_template_code
            boolean codeLooksSms = StringUtils.hasText(template.getCode()) && template.getCode().trim().toUpperCase().startsWith("SMS_");
            if (!codeLooksSms) {
                throw new IllegalArgumentException("SMS 渠道需要配置 smsTemplateCode（阿里云短信模板编码）");
            }
        }

        MessageTemplate exists = messageTemplateDao.findByCode(code);
        if (exists != null && (template.getId() == null || !exists.getId().equals(template.getId()))) {
            throw new IllegalArgumentException("code已存在：" + code);
        }

        if (template.getId() == null) {
            messageTemplateDao.insert(template);
        } else {
            int updated = messageTemplateDao.update(template);
            if (updated <= 0) {
                throw new IllegalArgumentException("模板不存在或已删除");
            }
        }
    }

    @Override
    public void deleteTemplate(Integer id) {
        if (messageTemplateDao == null) {
            throw new IllegalStateException("messageTemplateDao not configured");
        }
        if (id == null) {
            throw new IllegalArgumentException("id不能为空");
        }
        messageTemplateDao.deleteById(id);
    }

    @Override
    public PageResult listSendLogs(Integer page,
                                  Integer pageSize,
                                  String status,
                                  String channel,
                                  String templateCode,
                                  Integer memberId) {
        if (messageSendLogDao == null) {
            return new PageResult(0L, Collections.emptyList());
        }
        int currentPage = page == null || page < 1 ? 1 : page;
        int size = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100);
        PageHelper.startPage(currentPage, size);
        Page<MessageSendLog> pageData = messageSendLogDao.findByPage(
                trim(status),
                trim(channel),
                trim(templateCode),
                memberId);
        List rows = pageData == null ? Collections.emptyList() : pageData.getResult();
        long total = pageData == null ? 0L : pageData.getTotal();
        return new PageResult(total, rows);
    }

    @Override
    public void retrySendLog(Integer logId) {
        if (notificationSender == null) {
            throw new IllegalStateException("notificationSender not configured");
        }
        if (messageSendLogDao == null) {
            throw new IllegalStateException("messageSendLogDao not configured");
        }
        if (logId == null) {
            throw new IllegalArgumentException("logId不能为空");
        }
        MessageSendLog log = messageSendLogDao.findById(logId);
        if (log == null) {
            throw new IllegalArgumentException("发送记录不存在");
        }
        String channel = trim(log.getChannel());
        if ("EMAIL".equalsIgnoreCase(channel)) {
            notificationSender.retryEmailSendLog(logId);
            return;
        }
        if ("SMS".equalsIgnoreCase(channel)) {
            notificationSender.retrySmsSendLog(logId);
            return;
        }
        throw new IllegalArgumentException("仅支持重发 EMAIL/SMS 渠道");
    }

    private String trim(String s) {
        if (!StringUtils.hasText(s)) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private void validatePlaceholders(String tpl, String fieldName) {
        if (!StringUtils.hasText(tpl)) {
            return;
        }
        String s = tpl;
        if (s.indexOf("${") < 0) {
            return;
        }
        Set<String> keys = new HashSet<>();
        int idx = 0;
        while (true) {
            int start = s.indexOf("${", idx);
            if (start < 0) {
                break;
            }
            int end = s.indexOf('}', start + 2);
            if (end < 0) {
                throw new IllegalArgumentException(fieldName + " 存在未闭合的占位符：" + s.substring(start));
            }
            String key = s.substring(start + 2, end);
            key = key == null ? "" : key.trim();
            if (key.isEmpty()) {
                throw new IllegalArgumentException(fieldName + " 占位符不能为空：${}");
            }
            if (!VAR_KEY_PATTERN.matcher(key).matches()) {
                throw new IllegalArgumentException(fieldName + " 占位符变量名不合法：${" + key + "}（仅允许字母/数字/下划线，长度<=32）");
            }
            keys.add(key);
            if (keys.size() > 30) {
                throw new IllegalArgumentException(fieldName + " 占位符变量过多（<=30）");
            }
            idx = end + 1;
        }
    }
}
