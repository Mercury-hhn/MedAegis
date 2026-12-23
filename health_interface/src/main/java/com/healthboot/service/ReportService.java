package com.healthboot.service;

import com.healthboot.pojo.HealthReport;
import com.healthboot.pojo.HealthReportItem;
import com.healthboot.pojo.HealthReportVersion;

import java.util.List;
import java.util.Map;

public interface ReportService {


    Map<String, Object> getBusinessReportData() throws Exception;

    Map<String, Object> getBusinessReportData(List<Integer> institutionIds) throws Exception;

    List<Integer> findOrderByMonth(List<String> yearAndMonth) throws Exception;

    List<Map> findSetmealMoney();

    Map<String, Object> getMemberAgeReport();

    Map<String, Object> getMemberAgeReport(List<Integer> institutionIds);

    List<Integer> findArriveByMonth(List<String> yearAndMonth) throws Exception;

    Map<String, Object> getPersonCount();

    Map<String, Object> getPersonCount(List<Integer> institutionIds);

    List<Integer> findMemberCountByMonths(List<String> months, List<Integer> institutionIds);

    List<Map<String, Object>> findSetmealCount(List<Integer> institutionIds);

    HealthReport generateHealthReport(Map<String, Object> formData);

    void publishHealthReport(Integer reportId, String operator);

    void invalidateHealthReport(Integer reportId, String operator, String reason);

    void resendHealthReport(Integer reportId, String operator);

    List<HealthReport> findHealthReports(Integer memberId, String startDate, String endDate, String institutionName, String keyword, String reportStatus);

    HealthReport getHealthReportDetail(Integer reportId, Integer memberId, boolean increaseQueryCount);

    List<HealthReportVersion> findHealthReportVersions(Integer reportId);

    Map<String, Object> getHealthReportMetrics(String startDate, String endDate, List<Integer> institutionIds);

    List<HealthReport> findHealthReportsByPatient(Integer memberId,
                                                  String patientIdCard,
                                                  String startDate,
                                                  String endDate,
                                                  String institutionName,
                                                  String keyword,
                                                  String reportStatus);

    List<Map<String, Object>> findHealthReportTrend(Integer memberId,
                                                    String patientIdCard,
                                                    String startDate,
                                                    String endDate,
                                                    String institutionName);

    /**
     * 报告指标明细（用于“指标级趋势/异常点高亮/报告结构化展示”）
     */
    List<HealthReportItem> findHealthReportItems(Integer reportId, Integer memberId);

    /**
     * 指标选项（去重后的指标列表）
     */
    List<Map<String, Object>> findHealthReportIndicatorOptions(Integer memberId,
                                                               String patientIdCard,
                                                               String startDate,
                                                               String endDate,
                                                               String institutionName);

    /**
     * 指标级趋势（时间序列）
     */
    List<Map<String, Object>> findHealthReportIndicatorTrend(Integer memberId,
                                                             String patientIdCard,
                                                             String indicatorCode,
                                                             String startDate,
                                                             String endDate,
                                                             String institutionName);

    /**
     * 后台：报告审核列表（含最新审核记录）
     */
    List<Map<String, Object>> listHealthReportsForAudit(String auditStatus,
                                                        String reportStatus,
                                                        String startDate,
                                                        String endDate,
                                                        String keyword,
                                                        List<Integer> institutionIds);

    /**
     * 获取报告最新审核记录
     */
    Map<String, Object> getLatestHealthReportAudit(Integer reportId);

    /**
     * 审核通过（写审核记录 + 发布报告）
     */
    void approveHealthReportAudit(Integer reportId, String auditor, String signature, String remark, List<Integer> institutionIds);

    /**
     * 审核驳回（写审核记录）
     */
    void rejectHealthReportAudit(Integer reportId, String auditor, String remark, List<Integer> institutionIds);

    /**
     * 报告访问/下载留痕
     */
    void logHealthReportAccess(Integer reportId,
                               Integer memberId,
                               String operator,
                               String role,
                               String action,
                               String channel,
                               String remark);

    /**
     * 报告访问日志（后台查看）
     */
    List<Map<String, Object>> listHealthReportAccessLogs(Integer reportId, String action);

    /**
     * 健康管理师工作量/效果统计（后台报表）
     */
    List<Map<String, Object>> getHealthManagerWorkload(String startDate, String endDate, List<Integer> institutionIds);
}
