package com.healthboot.service;

import com.healthboot.entity.CheckItemDeleteException;
import com.healthboot.entity.PageResult;
import com.healthboot.entity.QueryPageBean;
import com.healthboot.entity.Result;
import com.healthboot.pojo.CheckItem;
import com.healthboot.pojo.Member;

import java.util.List;

public interface CheckItemService {
    //新增功能
    void add(CheckItem checkItem);
    //分页查询
    PageResult findPage(QueryPageBean queryPageBean);
    //根据id删除
    void deltetByid(Integer id) throws CheckItemDeleteException;
    //编辑
    void edit(CheckItem checkItem);
    //不带分页的查询所有
    List<CheckItem> findAll();

    List<CheckItem> findItem(Member member);
}
