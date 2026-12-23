package com.healthboot.controller;

import org.apache.dubbo.config.annotation.Reference;
import com.healthboot.constant.MessageConstant;
import com.healthboot.entity.PageResult;
import com.healthboot.entity.QueryPageBean;
import com.healthboot.entity.Result;
import com.healthboot.pojo.Menu;
import com.healthboot.pojo.Role;
import com.healthboot.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/user")
public class UserController {
    @Reference
    private UserService userService;
    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @RequestMapping("/getUsername")
    public Result getUsername() {
        //获得当前登录用户的用户名
        User user = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (user != null) {
            String username = user.getUsername();
            return new Result(true, MessageConstant.GET_USERNAME_SUCCESS, username);
        }
        return new Result(false, MessageConstant.GET_USERNAME_FAIL);
    }

    //查询当前角色的所有菜单
    @RequestMapping("/getAllMenus")
    public Result getAllMenus() {
        try {
            //springsecurity完成认证后，获取保存在安全框架中的user对象
            User loginUser =
                    (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();

            //获取登录的用户名
            if (loginUser != null) {
                String username = loginUser.getUsername();

                com.healthboot.pojo.User user = userService.findByUsername(username);

                user.setStation("1");
                userService.editUser(user);

                LinkedHashSet<Menu> menus = userService.getAllMenusById(user.getId());

                return new Result(true, MessageConstant.GET_USERNAME_SUCCESS, menus);
            }
            return new Result(false, MessageConstant.GET_USERNAME_FAIL);
        } catch (Exception e) {
            e.getStackTrace();
            return new Result(false, MessageConstant.GET_USERNAME_FAIL);
        }
    }

    //查询所有用户
    @RequestMapping("/findPage")
    public PageResult findPage(@RequestBody QueryPageBean queryPageBean) {
        return userService.findPage(queryPageBean);
    }


    //没有分页的查询全部角色
    @RequestMapping("/findAllRoles")
    public Result findAllRoles() {
        try {
            List<Role> list = userService.findAllRoles();
            return new Result(true, MessageConstant.GET_ROLE_SUCCESS, list);
        } catch (Exception e) {
            e.getStackTrace();
            return new Result(false, MessageConstant.GET_ROLE_FAIL);
        }
    }

    //添加用户
    @RequestMapping("/add")
    public Result add(Integer[] roleIds, Integer[] institutionIds, @RequestBody com.healthboot.pojo.User user) {
        try {
            if (user == null || user.getUsername() == null || user.getPassword() == null) {
                return new Result(false, MessageConstant.ADD_USER_FAIL);
            }

            //对密码进行加密处理
            String encode = passwordEncoder.encode(user.getPassword());
            user.setPassword(encode);

            //通过username查找是否有相同用户，如果有添加失败
            com.healthboot.pojo.User oldUser = userService.findByUsername(user.getUsername());
            if (oldUser != null) {
                return new Result(false, "用户名已存在，请重新添加");
            }

            userService.add(roleIds, user);
            try {
                com.healthboot.pojo.User created = userService.findByUsername(user.getUsername());
                if (created != null && created.getId() != null) {
                    userService.saveUserInstitutions(created.getId(), institutionIds);
                }
            } catch (Exception ignored) {
            }
            return new Result(true, MessageConstant.ADD_USER_SUCCESS);
        } catch (Exception e) {
            e.getStackTrace();
            return new Result(false, MessageConstant.ADD_USER_FAIL);
        }
    }

    //单纯的修改用户的密码
    @RequestMapping("/changePassword")
    public Result changePassword(@RequestBody Map map) {
        try {
            //查询当前登录用户
            User loginUser =
                    (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();

            //根据用户名查找当前用户
            com.healthboot.pojo.User user = userService.findByUsername(loginUser.getUsername());

            String password = (String) map.get("password");
            String senPassword = (String) map.get("senPassword");

            if (password != null && password.equals(senPassword)) {
                user.setPassword(passwordEncoder.encode(password));
            }

            userService.upload(user);


            return new Result(true, "修改密码成功");
        } catch (Exception e) {
            return new Result(false, "修改密码失败");
        }
    }

    //编辑用户
    @RequestMapping("/edit")
    public Result edit(Integer[] roleIds, Integer[] institutionIds, @RequestBody com.healthboot.pojo.User user) {
        try {
            if (user == null || user.getUsername() == null || user.getPassword() == null) {
                return new Result(false, MessageConstant.EDIT_USER_FAIL);
            }
            //查询当前登录用户
            User loginUser =
                    (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            //查询修改前的用户
            com.healthboot.pojo.User oldUser = userService.findById(user.getId());

            if (oldUser == null) {
                return new Result(false, MessageConstant.EDIT_USER_FAIL);
            }

            /*//判断当前用户是不是登录用户且当前用户状态有没有变成禁用，禁用无法修改
            if (loginUser.getUsername().equals(oldUser.getUsername()) && user.getStation().equals('0')) {
                return new Result(false, MessageConstant.EDIT_USER_FAIL + ",当前登录用户状态无法修改");
            }*/
            //如果用户名发生修改，编辑失败
            if (!oldUser.getUsername().equals(user.getUsername())) {
                return new Result(false, MessageConstant.EDIT_USER_FAIL + ",用户名无法被修改");
            }
            //判断用户密码是否发生改变，发生改变就对新密码进行加密处理
            if (!user.getPassword().equals(oldUser.getPassword())) {
                String encode = passwordEncoder.encode(user.getPassword());
                user.setPassword(encode);
            }
            userService.edit(roleIds, user);
            try {
                userService.saveUserInstitutions(user.getId(), institutionIds);
            } catch (Exception ignored) {
            }
            return new Result(true, MessageConstant.EDIT_USER_SUCCESS);
        } catch (Exception e) {
            e.getStackTrace();
            return new Result(false, MessageConstant.EDIT_USER_FAIL);
        }
    }

    @RequestMapping("/findInstitutionIdsByUid")
    public Result findInstitutionIdsByUid(Integer uId) {
        if (uId == null) {
            return new Result(false, "uId不能为空");
        }
        try {
            List<Integer> ids = userService.findInstitutionIdsByUserId(uId);
            return new Result(true, "查询成功", ids);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }


    //通过用户id查找所有与用户有关的角色id
    @RequestMapping("/findRoleIdByUid")
    public Result findRoleIdByUid(Integer uId) {
        try {
            List<Integer> roleIds = userService.findRoleIdByUid(uId);
            return new Result(true, MessageConstant.GET_ROLE_SUCCESS, roleIds);
        } catch (Exception e) {
            e.getStackTrace();
            return new Result(false, MessageConstant.GET_ROLE_FAIL);
        }
    }

    //删除角色
    @RequestMapping("/delete")
    public Result delete(@RequestBody com.healthboot.pojo.User user) {
        try {
            //通过用户id删除用户
            //查询当前登录用户，如果用户是当前登录用户则无法删除
            User loginUser =
                    (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            if (loginUser.getUsername().equals(user.getUsername())) {
                return new Result(false, MessageConstant.DELETE_USER_FAIL + ",当前登录用户无法被删除");
            }
            userService.delete(user);
            return new Result(true, MessageConstant.DELETE_USER_SUCCESS);
        } catch (Exception e) {
            e.getStackTrace();
            return new Result(false, MessageConstant.DELETE_USER_FAIL);
        }
    }


    //用户退出
    @RequestMapping("/quit")
    public void quit() {
        User loginUser =
                (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        com.healthboot.pojo.User user = userService.findByUsername(loginUser.getUsername());
        user.setStation("0");
        userService.editUser(user);
    }
}
