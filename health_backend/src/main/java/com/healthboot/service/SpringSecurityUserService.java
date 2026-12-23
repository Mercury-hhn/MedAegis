package com.healthboot.service;

import org.apache.dubbo.config.annotation.Reference;
import com.healthboot.pojo.Permission;
import com.healthboot.pojo.Role;
import com.healthboot.pojo.User;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Component
public class SpringSecurityUserService implements UserDetailsService {
    @Reference
    private UserService userService;
    //根据用户名查询数据库获取用户信息
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {

        User user =userService.findByUsername(username);
        if (user==null){
            throw new UsernameNotFoundException("用户不存在: " + username);
        }
        Set<Role> roles = user.getRoles();
        List<SimpleGrantedAuthority> authorities=new ArrayList<>();
        if (roles!=null&&roles.size()>0){
            for (Role role : roles) {
                authorities.add(new SimpleGrantedAuthority(role.getKeyword()));
                Set<Permission> permissions = role.getPermissions();
                if (permissions!=null&&permissions.size()>0){
                    for (Permission permission : permissions) {
                        authorities.add(new SimpleGrantedAuthority(permission.getKeyword()));
                    }
                }
            }
        }
        return new org.springframework.security.core.userdetails.User(username,user.getPassword(),authorities);
    }
}
