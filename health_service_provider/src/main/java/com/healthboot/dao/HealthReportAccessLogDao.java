package com.healthboot.dao;

import com.healthboot.pojo.HealthReportAccessLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface HealthReportAccessLogDao {

    void addLog(HealthReportAccessLog log);

    List<Map<String, Object>> listByReportId(@Param("reportId") Integer reportId, @Param("action") String action);
}

