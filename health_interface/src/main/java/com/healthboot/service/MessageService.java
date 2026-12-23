package com.healthboot.service;

import com.healthboot.entity.PageResult;

/**
 * 会员站内消息（消息中心）
 */
public interface MessageService {

    PageResult myList(Integer memberId, Integer page, Integer pageSize, Boolean onlyUnread, String category);

    Integer unreadCount(Integer memberId, String category);

    void markRead(Integer memberId, Integer messageId);

    void markAllRead(Integer memberId, String category);

    /**
     * 批量清理已读消息
     *
     * @return 删除条数
     */
    int clearRead(Integer memberId, String category);
}
