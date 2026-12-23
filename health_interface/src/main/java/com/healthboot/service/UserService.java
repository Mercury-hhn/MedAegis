package com.healthboot.service;

import com.healthboot.entity.PageResult;
import com.healthboot.entity.QueryPageBean;
import com.healthboot.pojo.Menu;
import com.healthboot.pojo.Role;
import com.healthboot.pojo.User;

import java.util.LinkedHashSet;
import java.util.List;

public interface UserService {

    User findByUsername(String username);

    PageResult findPage(QueryPageBean queryPageBean);

    List<Role> findAllRoles();

    void add(Integer[] roleIds, User user);

    void edit(Integer[] roleIds, User user);

    List<Integer> findRoleIdByUid(Integer uId);

    void delete(User user);

    LinkedHashSet<Menu> getAllMenusById(Integer id);

    void upload(User user);

    User findById(Integer id);

    void editUser(User user);

    List<Integer> findInstitutionIdsByUserId(Integer userId);

    void saveUserInstitutions(Integer userId, Integer[] institutionIds);
}
