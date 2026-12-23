package com.healthboot.dao;

import com.healthboot.pojo.MemberFeedback;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Map;

@Mapper
public interface MemberFeedbackDao {
    MemberFeedback findByMemberAndBiz(@Param("memberId") Integer memberId,
                                      @Param("bizType") String bizType,
                                      @Param("bizId") Integer bizId);

    int insert(MemberFeedback feedback);

    int update(MemberFeedback feedback);

    Map<String, Object> summarizeByBiz(@Param("bizType") String bizType, @Param("bizId") Integer bizId);
}
