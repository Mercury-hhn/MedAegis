package com.healthboot.dao;

import com.healthboot.pojo.HealthReport;
import com.healthboot.pojo.HealthReportVersion;
import com.healthboot.pojo.Member;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Map;

@Mapper
public interface ReportDao {
    /**
     * 查询已预约的套餐的名称和对应的已预约的套餐的数量
     * @return
     */
    Integer findOrderByMonth(String date);

    Integer findArriveByMonth(String date2String);

    List<Map> findSetmealMoney();

    List<Member> findMembersForStats(@Param("institutionIds") List<Integer> institutionIds);

    Integer findMemberCountBeforeDateWithScope(@Param("month") String month,
                                               @Param("institutionIds") List<Integer> institutionIds);

    Integer findMemberCountByDateWithScope(@Param("date") String date,
                                           @Param("institutionIds") List<Integer> institutionIds);

    Integer findMemberTotalCountWithScope(@Param("institutionIds") List<Integer> institutionIds);

    Integer findMemberCountAfterDateWithScope(@Param("date") String date,
                                              @Param("institutionIds") List<Integer> institutionIds);

    Integer findOrderCountByDateWithScope(@Param("date") String date,
                                          @Param("institutionIds") List<Integer> institutionIds);

    Integer findOrderCountAfterDateWithScope(@Param("date") String date,
                                             @Param("institutionIds") List<Integer> institutionIds);

    Integer findVisitsCountByDateWithScope(@Param("date") String date,
                                           @Param("institutionIds") List<Integer> institutionIds);

    Integer findVisitsCountAfterDateWithScope(@Param("date") String date,
                                              @Param("institutionIds") List<Integer> institutionIds);

    List<Map> findHotSetmealWithScope(@Param("institutionIds") List<Integer> institutionIds);

    List<Map<String, Object>> findSetmealCountWithScope(@Param("institutionIds") List<Integer> institutionIds);

    void addHealthReport(HealthReport report);

    void updateHealthReport(HealthReport report);

    HealthReport findHealthReportById(@Param("reportId") Integer reportId);

    HealthReport findHealthReportByIdForMember(@Param("reportId") Integer reportId, @Param("memberId") Integer memberId);

    Integer findMaxReportVersionNo(@Param("reportId") Integer reportId);

    void addHealthReportVersion(HealthReportVersion version);

    List<HealthReport> findHealthReports(@Param("memberId") Integer memberId,
                                         @Param("startDate") String startDate,
                                         @Param("endDate") String endDate,
                                         @Param("institutionName") String institutionName,
                                         @Param("keyword") String keyword,
                                         @Param("reportStatus") String reportStatus);

    List<HealthReport> findHealthReportsByPatient(@Param("memberId") Integer memberId,
                                                  @Param("patientIdCard") String patientIdCard,
                                                  @Param("startDate") String startDate,
                                                  @Param("endDate") String endDate,
                                                  @Param("institutionName") String institutionName,
                                                  @Param("keyword") String keyword,
                                                  @Param("reportStatus") String reportStatus);

    List<HealthReportVersion> findHealthReportVersions(@Param("reportId") Integer reportId);

    void increaseQueryCount(@Param("reportId") Integer reportId);

    Integer countHealthReportsByOrderId(@Param("orderId") Integer orderId);

    List<Map<String, Object>> findHealthReportTrend(@Param("memberId") Integer memberId,
                                                    @Param("patientIdCard") String patientIdCard,
                                                    @Param("startDate") String startDate,
                                                    @Param("endDate") String endDate,
                                                    @Param("institutionName") String institutionName);

    Integer countHealthReports(@Param("startDate") String startDate,
                               @Param("endDate") String endDate,
                               @Param("institutionIds") List<Integer> institutionIds);

    Integer countHighRiskReports(@Param("startDate") String startDate,
                                 @Param("endDate") String endDate,
                                 @Param("institutionIds") List<Integer> institutionIds);

    Integer sumAbnormalCount(@Param("startDate") String startDate,
                             @Param("endDate") String endDate,
                             @Param("institutionIds") List<Integer> institutionIds);

    Integer sumIndicatorCount(@Param("startDate") String startDate,
                              @Param("endDate") String endDate,
                              @Param("institutionIds") List<Integer> institutionIds);

    Integer sumQueryCount(@Param("startDate") String startDate,
                          @Param("endDate") String endDate,
                          @Param("institutionIds") List<Integer> institutionIds);

    List<Map<String, Object>> countReportsByStatus(@Param("startDate") String startDate,
                                                   @Param("endDate") String endDate,
                                                   @Param("institutionIds") List<Integer> institutionIds);

    List<Map<String, Object>> getHealthManagerWorkload(@Param("startDate") String startDate,
                                                       @Param("endDate") String endDate,
                                                       @Param("institutionIds") List<Integer> institutionIds);

}
