package com.healthboot.dao;

import com.healthboot.pojo.MemberFamily;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface MemberFamilyDao {
    List<MemberFamily> findByMemberId(Integer memberId);

    MemberFamily findById(@Param("id") Integer id);

    int insert(MemberFamily memberFamily);

    int update(MemberFamily memberFamily);

    int deleteById(@Param("id") Integer id);

    int deleteByIdForMember(@Param("id") Integer id, @Param("memberId") Integer memberId);
}
