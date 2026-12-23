package com.healthboot.dao;

import com.healthboot.pojo.FollowupTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Map;

@Mapper
public interface FollowupTaskDao {

    void addTask(FollowupTask task);

    int countByReportAndManager(@Param("reportId") Integer reportId, @Param("managerName") String managerName);

    void markDone(@Param("taskId") Integer taskId,
                  @Param("managerName") String managerName,
                  @Param("doneTime") Date doneTime,
                  @Param("doneNote") String doneNote);

    Map<String, Object> getTaskDetail(@Param("taskId") Integer taskId, @Param("managerName") String managerName);

    List<Map<String, Object>> listManagerTasks(@Param("managerName") String managerName,
                                               @Param("status") String status,
                                               @Param("dueStart") String dueStart,
                                               @Param("dueEnd") String dueEnd,
                                               @Param("keyword") String keyword);
}

