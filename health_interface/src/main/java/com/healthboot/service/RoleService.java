package com.healthboot.service;

import com.healthboot.entity.PageResult;
import com.healthboot.entity.QueryPageBean;
import com.healthboot.entity.Result;
import com.healthboot.pojo.Menu;
import com.healthboot.pojo.Permission;
import com.healthboot.pojo.Role;
import com.healthboot.pojo.User;

import java.util.List;
import java.util.Set;

public interface RoleService {


    PageResult findPage(QueryPageBean queryPageBean);

    Set<Permission> findAllPermission();

    Set<Menu> findAllMenus();

    List<Role> findByName2Kd(String name, String keyword);

    void add(Integer[] permissionIds, Integer[] menuIds, Role role);

    List<Integer> findPermissionIdByrid(Integer rId);

    List<Integer> findMenuIdByrid(Integer rId);

    void edit(Integer[] permissionIds, Integer[] menuIds, Role role);

    Role findById(Integer id);

    Set<Permission> findPmByrId(Integer id);

    Set<Menu> findMnByrId(Integer id);

    List<User> findUsById(Integer id);

    void deleterole(Integer id);
}
