package com.healthboot.service;

import java.util.Map;

/**
 * 体检报告解读与反馈（B5）
 */
public interface ReportInterpretationService {

    /**
     * 管理端查看某报告的解读与反馈
     */
    Map<String, Object> detailForManager(Integer reportId);

    /**
     * 会员端查看某报告的解读与反馈（仅本人可见）
     */
    Map<String, Object> detailForMember(Integer reportId, Integer memberId);

    /**
     * 管理端保存/更新解读内容（按 reportId upsert）
     */
    void saveInterpretation(Integer reportId, String managerName, String content);

    /**
     * 会员反馈（如未创建解读记录，则自动创建空解读记录承载会话）
     */
    void addMemberReply(Integer reportId, Integer memberId, String content);

    /**
     * 管理端回复（如未创建解读记录，则自动创建空解读记录承载会话）
     */
    void addManagerReply(Integer reportId, String managerName, String content);
}

