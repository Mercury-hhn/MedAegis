package com.healthboot.service;

import java.util.List;
import java.util.Map;

/**
 * 随访任务/工作台（健康管理师）
 *
 * <p>用于补齐开题评估中的“待随访列表/任务化工作台/结果量化/与AI联动”。</p>
 */
public interface FollowupTaskService {

    /**
     * 管理师任务列表（默认返回最近/待办为主）
     */
    List<Map<String, Object>> listManagerTasks(String managerName,
                                               String status,
                                               String dueStart,
                                               String dueEnd,
                                               String keyword);

    /**
     * 单任务详情（含会员信息）
     */
    Map<String, Object> getTaskDetail(Integer taskId, String managerName);

    /**
     * 完成随访任务（会写入随访记录，同时更新任务状态）
     */
    void completeTask(Integer taskId,
                      String managerName,
                      Integer resultScore,
                      String resultLevel,
                      String note,
                      String aiScript);

    /**
     * 任务随访记录列表
     */
    List<Map<String, Object>> listTaskRecords(Integer taskId, String managerName);

    /**
     * 创建随访任务（手动创建/补录）
     */
    void createTask(Integer memberId,
                    Integer reportId,
                    String managerName,
                    String riskLevel,
                    String dueDate,
                    String goal);
}

