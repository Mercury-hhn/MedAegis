package com.healthboot.dao;

import com.healthboot.pojo.HealthReportItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface HealthReportItemDao {

    void addHealthReportItem(HealthReportItem item);

    List<HealthReportItem> findByReportId(@Param("reportId") Integer reportId);

    List<Map<String, Object>> findIndicatorOptions(@Param("memberId") Integer memberId,
                                                   @Param("patientIdCard") String patientIdCard,
                                                   @Param("startDate") String startDate,
                                                   @Param("endDate") String endDate,
                                                   @Param("institutionName") String institutionName);

    List<Map<String, Object>> findIndicatorTrend(@Param("memberId") Integer memberId,
                                                 @Param("patientIdCard") String patientIdCard,
                                                 @Param("indicatorCode") String indicatorCode,
                                                 @Param("startDate") String startDate,
                                                 @Param("endDate") String endDate,
                                                 @Param("institutionName") String institutionName);
}

