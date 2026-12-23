package com.healthboot.dao;

import com.healthboot.pojo.HealthReportAudit;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface HealthReportAuditDao {

    void addAudit(HealthReportAudit audit);

    Map<String, Object> findLatestByReportId(@Param("reportId") Integer reportId);

    List<Map<String, Object>> listReportsForAudit(@Param("auditStatus") String auditStatus,
                                                  @Param("reportStatus") String reportStatus,
                                                  @Param("startDate") String startDate,
                                                  @Param("endDate") String endDate,
                                                  @Param("keyword") String keyword,
                                                  @Param("institutionIds") List<Integer> institutionIds);
}
