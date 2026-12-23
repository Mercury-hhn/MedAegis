package com.healthboot.service;

import com.healthboot.entity.PageResult;
import com.healthboot.entity.QueryPageBean;
import com.healthboot.pojo.Permission;
import com.healthboot.pojo.Role;

import java.util.List;

public interface PermissionService {

    PageResult findPage(QueryPageBean queryPageBean);

    void add(Permission permission);

    Permission findByPmName2KeyWord(String name, String keyword);

    void edit(Permission permission);

    List<Role> findRolesByPmId(Integer id);

    void delete(Integer id);

    List<Permission> findAllPermissionZF();
}
