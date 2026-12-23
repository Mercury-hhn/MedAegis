package com.healthboot.service.impl;

import com.healthboot.dao.FollowupRecordDao;
import com.healthboot.dao.FollowupTaskDao;
import com.healthboot.pojo.FollowupRecord;
import com.healthboot.pojo.FollowupTask;
import com.healthboot.service.FollowupTaskService;
import com.healthboot.utils.DateUtils;
import org.apache.dubbo.config.annotation.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;

@Service(interfaceClass = FollowupTaskService.class)
@Transactional
public class FollowupTaskServiceImpl implements FollowupTaskService {

    @Autowired
    private FollowupTaskDao followupTaskDao;

    @Autowired
    private FollowupRecordDao followupRecordDao;

    @Override
    public List<Map<String, Object>> listManagerTasks(String managerName, String status, String dueStart, String dueEnd, String keyword) {
        if (!StringUtils.hasText(managerName)) {
            throw new IllegalArgumentException("managerName is required");
        }
        return followupTaskDao.listManagerTasks(managerName.trim(),
                StringUtils.hasText(status) ? status.trim() : null,
                StringUtils.hasText(dueStart) ? dueStart.trim() : null,
                StringUtils.hasText(dueEnd) ? dueEnd.trim() : null,
                StringUtils.hasText(keyword) ? keyword.trim() : null);
    }

    @Override
    public Map<String, Object> getTaskDetail(Integer taskId, String managerName) {
        if (taskId == null) {
            throw new IllegalArgumentException("taskId is required");
        }
        if (!StringUtils.hasText(managerName)) {
            throw new IllegalArgumentException("managerName is required");
        }
        return followupTaskDao.getTaskDetail(taskId, managerName.trim());
    }

    @Override
    public void completeTask(Integer taskId, String managerName, Integer resultScore, String resultLevel, String note, String aiScript) {
        if (taskId == null) {
            throw new IllegalArgumentException("taskId is required");
        }
        if (!StringUtils.hasText(managerName)) {
            throw new IllegalArgumentException("managerName is required");
        }
        Map<String, Object> task = followupTaskDao.getTaskDetail(taskId, managerName.trim());
        if (task == null || task.isEmpty()) {
            throw new IllegalArgumentException("task not found");
        }
        Integer memberId = task.get("memberId") == null ? null : Integer.valueOf(String.valueOf(task.get("memberId")));
        Date now = new Date();

        String doneNote = StringUtils.hasText(note) ? note.trim() : "";
        followupTaskDao.markDone(taskId, managerName.trim(), now, doneNote);

        FollowupRecord record = new FollowupRecord();
        record.setTaskId(taskId);
        record.setMemberId(memberId);
        record.setManagerName(managerName.trim());
        record.setRecordTime(now);
        record.setResultScore(resultScore);
        record.setResultLevel(StringUtils.hasText(resultLevel) ? resultLevel.trim() : "");
        record.setNote(doneNote);
        record.setAiScript(StringUtils.hasText(aiScript) ? aiScript.trim() : "");
        record.setCreatedTime(now);
        followupRecordDao.addRecord(record);
    }

    @Override
    public List<Map<String, Object>> listTaskRecords(Integer taskId, String managerName) {
        if (taskId == null) {
            throw new IllegalArgumentException("taskId is required");
        }
        if (!StringUtils.hasText(managerName)) {
            throw new IllegalArgumentException("managerName is required");
        }
        Map<String, Object> task = followupTaskDao.getTaskDetail(taskId, managerName.trim());
        if (task == null || task.isEmpty()) {
            return Collections.emptyList();
        }
        List<Map<String, Object>> records = followupRecordDao.listByTaskId(taskId);
        return records == null ? Collections.emptyList() : records;
    }

    @Override
    public void createTask(Integer memberId, Integer reportId, String managerName, String riskLevel, String dueDate, String goal) {
        if (memberId == null) {
            throw new IllegalArgumentException("memberId is required");
        }
        if (!StringUtils.hasText(managerName)) {
            managerName = "管理员";
        }
        Date now = new Date();
        FollowupTask task = new FollowupTask();
        task.setMemberId(memberId);
        task.setReportId(reportId);
        task.setManagerName(managerName.trim());
        task.setRiskLevel(StringUtils.hasText(riskLevel) ? riskLevel.trim() : "");
        task.setStatus("PENDING");
        task.setGoal(StringUtils.hasText(goal) ? goal.trim() : "");
        task.setCreatedTime(now);
        task.setUpdatedTime(now);
        task.setDoneNote("");

        if (StringUtils.hasText(dueDate)) {
            try {
                task.setDueDate(DateUtils.parseString2Date(dueDate.trim(), "yyyy-MM-dd"));
            } catch (Exception ignored) {
            }
        }
        followupTaskDao.addTask(task);
    }
}

