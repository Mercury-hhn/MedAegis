package com.healthboot.dao;

import com.healthboot.pojo.FollowupRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface FollowupRecordDao {

    void addRecord(FollowupRecord record);

    List<Map<String, Object>> listByTaskId(@Param("taskId") Integer taskId);
}

