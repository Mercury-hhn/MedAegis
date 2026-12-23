package com.healthboot.service;

import com.healthboot.entity.PageResult;
import com.healthboot.pojo.MessageTemplate;

/**
 * A9: 通知与消息管理（后台）
 */
public interface NotificationAdminService {

    PageResult listTemplates(Integer page,
                             Integer pageSize,
                             String keyword,
                             Integer enabled,
                             String channel,
                             String category);

    void saveTemplate(MessageTemplate template);

    void deleteTemplate(Integer id);

    PageResult listSendLogs(Integer page,
                            Integer pageSize,
                            String status,
                            String channel,
                            String templateCode,
                            Integer memberId);

    void retrySendLog(Integer logId);
}

