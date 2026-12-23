package com.healthboot.security;

import com.healthboot.pojo.User;
import com.healthboot.service.UserService;
import org.apache.dubbo.config.annotation.Reference;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Component
public class InstitutionScopeHelper {

    @Reference
    private UserService userService;

    public List<Integer> getAllowedInstitutionIdsOrNull() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return Collections.emptyList();
        }
        if (hasAuthority(authentication, "ROLE_ADMIN") || hasAuthority(authentication, "LOOK_ALL")) {
            return null;
        }
        String username = authentication.getName();
        if (username == null || username.trim().isEmpty()) {
            return Collections.emptyList();
        }
        if ("admin".equalsIgnoreCase(username.trim())) {
            return null;
        }
        User user = userService.findByUsername(username.trim());
        if (user == null || user.getId() == null) {
            return Collections.emptyList();
        }
        List<Integer> institutionIds = userService.findInstitutionIdsByUserId(user.getId());
        return institutionIds == null ? Collections.<Integer>emptyList() : institutionIds;
    }

    public boolean isAllowedInstitutionId(Integer institutionId) {
        List<Integer> allowedIds = getAllowedInstitutionIdsOrNull();
        if (allowedIds == null) {
            return true;
        }
        if (institutionId == null || allowedIds.isEmpty()) {
            return false;
        }
        return allowedIds.contains(institutionId);
    }

    private boolean hasAuthority(Authentication authentication, String authority) {
        if (authentication == null || authority == null) {
            return false;
        }
        for (GrantedAuthority item : authentication.getAuthorities()) {
            if (item != null && authority.equals(item.getAuthority())) {
                return true;
            }
        }
        return false;
    }
}
