package com.healthboot.dao;

import com.github.pagehelper.Page;
import com.healthboot.dto.InterventionControlMemberDTO;
import com.healthboot.pojo.InterventionFeedback;
import com.healthboot.pojo.InterventionPlan;
import com.healthboot.pojo.InterventionPlanRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface Intervention_controlDao {
    Page<InterventionControlMemberDTO> selectIntervenByCondition(String queryString);

    void saveOrUpdatePlan(InterventionPlan plan);

    InterventionPlan findPlanByMemberId(Integer memberId);

    Integer findMaxVersionNo(@Param("memberId") Integer memberId);

    void addPlanRecord(InterventionPlanRecord planRecord);

    InterventionPlanRecord findLatestRecord(@Param("memberId") Integer memberId);

    List<InterventionPlanRecord> findRecordHistory(@Param("memberId") Integer memberId);

    InterventionPlanRecord findRecordById(@Param("recordId") Integer recordId);

    void upsertFeedback(InterventionFeedback feedback);

    List<InterventionFeedback> findFeedbackByMember(@Param("memberId") Integer memberId);
}
