package com.healthboot.service;

import java.util.List;
import java.util.Map;

public interface AdviceService {
    //添加干预信息 饮食 运动 建议 健康管理师
    void add(Integer tempOrderId, String[] foodIds, String[] sportIds, String username, String suggestion);

    /**
     * 建议审核列表（后台）
     */
    List<Map<String, Object>> listForAudit(String status, String startDate, String endDate, String keyword);

    /**
     * 建议审核通过
     */
    void approveSuggestion(Integer orderId, String auditor, String remark);

    /**
     * 建议审核驳回
     */
    void rejectSuggestion(Integer orderId, String auditor, String remark);
}
