package com.healthboot.dao;

import com.github.pagehelper.Page;
import com.healthboot.dto.PeopleClassView;
import com.healthboot.pojo.PeopleClass;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface PeopleClassDao {
    Page<PeopleClassView> selectViewByCondition(@Param("queryString") String queryString);

    PeopleClassView selectViewByMemberId(Integer memberId);

    PeopleClass selectByMemberId(Integer memberId);

    int insert(PeopleClass peopleClass);

    int update(PeopleClass peopleClass);

    int deleteByMemberId(Integer memberId);
}
