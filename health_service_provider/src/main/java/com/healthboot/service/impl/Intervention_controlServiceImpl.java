package com.healthboot.service.impl;

import org.apache.dubbo.config.annotation.Service;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.healthboot.dao.Intervention_controlDao;
import com.healthboot.dto.InterventionControlMemberDTO;
import com.healthboot.entity.PageResult;
import com.healthboot.entity.QueryPageBean;
import com.healthboot.pojo.InterventionFeedback;
import com.healthboot.pojo.InterventionPlan;
import com.healthboot.pojo.InterventionPlanRecord;
import com.healthboot.service.Intervention_controlService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service(interfaceClass = Intervention_controlService.class)
@Transactional
public class Intervention_controlServiceImpl implements Intervention_controlService {
    @Autowired
    private Intervention_controlDao interventionControlDao;

    @Override
    public PageResult findPage(QueryPageBean queryPageBean) {
        Integer currentPage = queryPageBean.getCurrentPage();
        Integer pageSize = queryPageBean.getPageSize();
        String queryString = queryPageBean.getQueryString();

        PageHelper.startPage(currentPage, pageSize);
        Page<InterventionControlMemberDTO> page = interventionControlDao.selectIntervenByCondition(queryString);
        List<InterventionControlMemberDTO> rows = page.getResult()
                .stream()
                .peek(dto -> {
                    if (dto == null) {
                        return;
                    }
                    if (dto.getFood() == null) {
                        dto.setFood("");
                    }
                    if (dto.getSport() == null) {
                        dto.setSport("");
                    }
                    if (dto.getPlanComment() == null) {
                        dto.setPlanComment("");
                    }
                })
                .collect(Collectors.toList());
        return new PageResult(page.getTotal(), rows);
    }

    @Override
    public void edit(Map<String, Object> formData) {
        if (formData == null || formData.isEmpty()) {
            throw new IllegalArgumentException("formData must not be null");
        }
        Object idValue = formData.get("id");
        if (idValue == null) {
            throw new IllegalArgumentException("member id is required");
        }
        Integer memberId = Integer.valueOf(String.valueOf(idValue));
        String foodPlan = Objects.toString(formData.get("food"), "");
        String sportPlan = Objects.toString(formData.get("sport"), "");
        String comment = Objects.toString(formData.getOrDefault("planComment", formData.get("remark")), "");
        String updatedBy = Objects.toString(formData.getOrDefault("healthmanager", formData.get("updatedBy")), "system");
        if (!StringUtils.hasText(updatedBy)) {
            updatedBy = "system";
        }
        String changeReason = Objects.toString(formData.get("changeReason"), "管理师调整");
        if (!StringUtils.hasText(changeReason)) {
            changeReason = "管理师调整";
        }

        Date now = new Date();

        InterventionPlan plan = new InterventionPlan();
        plan.setMemberId(memberId);
        plan.setFoodPlan(foodPlan);
        plan.setSportPlan(sportPlan);
        plan.setComment(comment);
        plan.setUpdatedBy(updatedBy);
        plan.setUpdatedTime(now);
        plan.setStatus("ACTIVE");
        plan.setGoalAchieved(0);
        plan.setAchievedNote("");
        plan.setCloseReason("");
        plan.setCloseBy("");
        plan.setCloseTime(null);

        interventionControlDao.saveOrUpdatePlan(plan);

        Integer maxVersionNo = interventionControlDao.findMaxVersionNo(memberId);
        InterventionPlanRecord planRecord = new InterventionPlanRecord();
        planRecord.setMemberId(memberId);
        planRecord.setVersionNo(maxVersionNo == null ? 1 : maxVersionNo + 1);
        planRecord.setFoodPlan(foodPlan);
        planRecord.setSportPlan(sportPlan);
        planRecord.setComment(comment);
        planRecord.setUpdatedBy(updatedBy);
        planRecord.setUpdatedTime(now);
        planRecord.setChangeReason(changeReason);
        planRecord.setStatus("ACTIVE");
        planRecord.setGoalAchieved(0);
        planRecord.setAchievedNote("");
        planRecord.setCloseReason("");
        planRecord.setCloseBy("");
        planRecord.setCloseTime(null);
        interventionControlDao.addPlanRecord(planRecord);
    }

    @Override
    public void closePlan(Integer memberId,
                          Integer goalAchieved,
                          String achievedNote,
                          String closeReason,
                          String operator) {
        if (memberId == null) {
            throw new IllegalArgumentException("member id is required");
        }
        InterventionPlan plan = interventionControlDao.findPlanByMemberId(memberId);
        if (plan == null) {
            throw new IllegalArgumentException("intervention plan not found");
        }
        if ("CLOSED".equalsIgnoreCase(plan.getStatus())) {
            throw new IllegalStateException("intervention plan already closed");
        }

        String closeBy = StringUtils.hasText(operator) ? operator.trim() : "system";
        Date now = new Date();

        plan.setStatus("CLOSED");
        plan.setGoalAchieved(goalAchieved == null ? 0 : (goalAchieved == 1 ? 1 : 0));
        plan.setAchievedNote(achievedNote == null ? "" : achievedNote.trim());
        plan.setCloseReason(closeReason == null ? "" : closeReason.trim());
        plan.setCloseBy(closeBy);
        plan.setCloseTime(now);
        plan.setUpdatedBy(closeBy);
        plan.setUpdatedTime(now);
        interventionControlDao.saveOrUpdatePlan(plan);

        Integer maxVersionNo = interventionControlDao.findMaxVersionNo(memberId);
        InterventionPlanRecord record = new InterventionPlanRecord();
        record.setMemberId(memberId);
        record.setVersionNo(maxVersionNo == null ? 1 : maxVersionNo + 1);
        record.setFoodPlan(plan.getFoodPlan());
        record.setSportPlan(plan.getSportPlan());
        record.setComment(plan.getComment());
        record.setUpdatedBy(closeBy);
        record.setUpdatedTime(now);
        record.setChangeReason("关闭计划");
        record.setStatus("CLOSED");
        record.setGoalAchieved(plan.getGoalAchieved());
        record.setAchievedNote(plan.getAchievedNote());
        record.setCloseReason(plan.getCloseReason());
        record.setCloseBy(plan.getCloseBy());
        record.setCloseTime(plan.getCloseTime());
        interventionControlDao.addPlanRecord(record);
    }

    @Override
    public InterventionPlanRecord findLatestRecord(Integer memberId) {
        if (memberId == null) {
            throw new IllegalArgumentException("member id is required");
        }
        return interventionControlDao.findLatestRecord(memberId);
    }

    @Override
    public List<InterventionPlanRecord> findRecordHistory(Integer memberId) {
        if (memberId == null) {
            throw new IllegalArgumentException("member id is required");
        }
        return interventionControlDao.findRecordHistory(memberId);
    }

    @Override
    public void submitMemberFeedback(Integer memberId, Integer recordId, String confirmStatus, String feedbackText) {
        if (memberId == null) {
            throw new IllegalArgumentException("member id is required");
        }

        InterventionPlanRecord record;
        if (recordId == null) {
            record = interventionControlDao.findLatestRecord(memberId);
        } else {
            record = interventionControlDao.findRecordById(recordId);
        }

        if (record == null) {
            throw new IllegalArgumentException("intervention plan record not found");
        }
        if (!memberId.equals(record.getMemberId())) {
            throw new IllegalArgumentException("record does not belong to member");
        }
        if ("CLOSED".equalsIgnoreCase(record.getStatus())) {
            throw new IllegalStateException("intervention plan already closed");
        }

        InterventionFeedback feedback = new InterventionFeedback();
        feedback.setRecordId(record.getId());
        feedback.setMemberId(memberId);
        feedback.setConfirmStatus(StringUtils.hasText(confirmStatus) ? confirmStatus.trim() : "已确认");
        feedback.setFeedbackText(feedbackText == null ? "" : feedbackText.trim());
        feedback.setFeedbackTime(new Date());
        interventionControlDao.upsertFeedback(feedback);
    }

    @Override
    public List<InterventionFeedback> findFeedbackByMember(Integer memberId) {
        if (memberId == null) {
            throw new IllegalArgumentException("member id is required");
        }
        return interventionControlDao.findFeedbackByMember(memberId);
    }
}
