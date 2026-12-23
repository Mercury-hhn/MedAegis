package com.healthboot.service;

import com.healthboot.entity.PageResult;
import com.healthboot.entity.QueryPageBean;
import com.healthboot.pojo.Menu;
import com.healthboot.pojo.Role;

import java.util.List;
import java.util.Map;

public interface MenuService {


    PageResult findPage(QueryPageBean queryPageBean);

    List<Map<String, Integer>> findAllMenu();

    List<Menu> findByNameAndLkurl(String name, String linkUrl);

    void add(Menu menu);

    Menu findById(Integer id);

    void edit(Menu menu);

    List<Role> findRoleBymid(Integer id);

    Menu findmenuById(Integer id);

    void delete(Integer id);
}
