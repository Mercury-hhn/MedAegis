package com.healthboot.service;

import com.healthboot.pojo.MemberFamily;

import java.util.List;

public interface MemberFamilyService {
    List<MemberFamily> findByMemberId(Integer memberId);

    void saveOrUpdate(MemberFamily memberFamily);

    void deleteById(Integer id);

    /**
     * 用户侧删除：强制校验归属关系
     */
    void deleteByIdForMember(Integer memberId, Integer id);
}
