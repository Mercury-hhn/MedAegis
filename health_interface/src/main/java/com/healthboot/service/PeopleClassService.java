package com.healthboot.service;

import com.healthboot.dto.PeopleClassView;
import com.healthboot.entity.PageResult;
import com.healthboot.entity.QueryPageBean;
import com.healthboot.pojo.PeopleClass;

public interface PeopleClassService {
    PageResult findPage(QueryPageBean queryPageBean);

    PeopleClassView findViewByMemberId(Integer memberId);

    void saveOrUpdate(PeopleClass peopleClass);

    void deleteByMemberId(Integer memberId);
}
