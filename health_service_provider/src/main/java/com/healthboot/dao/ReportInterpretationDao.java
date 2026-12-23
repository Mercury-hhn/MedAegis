package com.healthboot.dao;

import com.healthboot.pojo.ReportInterpretation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ReportInterpretationDao {

    ReportInterpretation findByReportId(@Param("reportId") Integer reportId);

    ReportInterpretation findByReportIdForMember(@Param("reportId") Integer reportId,
                                                @Param("memberId") Integer memberId);

    int insert(ReportInterpretation interpretation);

    int updateContent(@Param("reportId") Integer reportId,
                      @Param("managerName") String managerName,
                      @Param("content") String content);
}

