package com.healthboot.service;

import com.healthboot.entity.PageResult;
import com.healthboot.entity.QueryPageBean;
import com.healthboot.pojo.InterventionFeedback;
import com.healthboot.pojo.InterventionPlanRecord;

import java.util.List;
import java.util.Map;

public interface Intervention_controlService {
    PageResult findPage(QueryPageBean queryPageBean);

    void edit(Map<String, Object> formData);

    /**
     * 关闭干预计划（达标/未达标）
     */
    void closePlan(Integer memberId,
                   Integer goalAchieved,
                   String achievedNote,
                   String closeReason,
                   String operator);

    InterventionPlanRecord findLatestRecord(Integer memberId);

    List<InterventionPlanRecord> findRecordHistory(Integer memberId);

    void submitMemberFeedback(Integer memberId, Integer recordId, String confirmStatus, String feedbackText);

    List<InterventionFeedback> findFeedbackByMember(Integer memberId);
}
