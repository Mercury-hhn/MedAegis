package com.healthboot.service;

import com.healthboot.entity.PageResult;
import com.healthboot.entity.QueryPageBean;
import com.healthboot.pojo.Scheme;

public interface SchemeService {
    PageResult findPage(QueryPageBean queryPageBean);

    void add(Scheme scheme);

    Scheme findById(Integer id);

    void edit(Scheme scheme);

    void delete(Integer id);
}
