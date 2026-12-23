package com.healthboot.dao;

import com.healthboot.pojo.ReportInterpretationReply;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ReportInterpretationReplyDao {

    List<ReportInterpretationReply> findByInterpretationId(@Param("interpretationId") Integer interpretationId);

    int insert(ReportInterpretationReply reply);
}

