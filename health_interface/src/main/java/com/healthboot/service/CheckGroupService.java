package com.healthboot.service;

import com.healthboot.entity.CheckItemDeleteException;
import com.healthboot.entity.PageResult;
import com.healthboot.entity.QueryPageBean;
import com.healthboot.pojo.CheckGroup;
import com.healthboot.pojo.CheckItem;
import com.healthboot.pojo.Member;
import com.healthboot.pojo.User;

import java.util.List;

public interface CheckGroupService {
    //新增功能
    void add(CheckGroup checkGroup, Integer[] checkitemIds);
    //分页查询
    PageResult findPage(QueryPageBean queryPageBean);
    //根据id查询
    CheckGroup findById(Integer checkgroupId);
    //根据检查组id查询其所关联的检查项的id
    List<Integer> findCheckitemIdsByCheckgroupId(Integer checkgroupId);
    //编辑
    void edit(CheckGroup checkGroup, Integer[] checkitemIds);
    //删除
    void delete(Integer id);
    //不带分页的查询所有
    List<CheckGroup> findAll();
    //提交检查项
    void submitCheckitem(Member member, Integer[] checkitemIds);
}
