package com.healthboot.service;

import com.healthboot.entity.PageResult;
import com.healthboot.entity.QueryPageBean;
import com.healthboot.pojo.Sport;

import java.util.List;

public interface SportService {
    PageResult findPage(QueryPageBean queryPageBean);

    void add(Sport sport);

    Sport findById(Integer id);

    void edit(Sport sport);

    void delete(Integer id);

    List<Sport> findAll();

    void save(List<Sport> sports);
}
