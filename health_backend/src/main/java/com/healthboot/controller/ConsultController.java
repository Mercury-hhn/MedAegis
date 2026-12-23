package com.healthboot.controller;

import com.healthboot.entity.Result;
import com.healthboot.pojo.Order;
import com.healthboot.security.InstitutionScopeHelper;
import com.healthboot.service.ConsultService;
import com.healthboot.service.OrderService;
import org.apache.dubbo.config.annotation.Reference;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/consult")
public class ConsultController {

    @Reference
    private ConsultService consultService;

    @Reference
    private OrderService orderService;

    @Autowired
    private InstitutionScopeHelper institutionScopeHelper;

    @RequestMapping("/manager/sessions")
    public Result managerSessions() {
        try {
            String username = currentUsername();
            List<Map<String, Object>> data = listSessionsForCurrentManager(username);
            List<Integer> allowedInstitutionIds = institutionScopeHelper.getAllowedInstitutionIdsOrNull();
            if (allowedInstitutionIds != null) {
                List<Map<String, Object>> filtered = new ArrayList<>();
                Map<Integer, Boolean> memberOkCache = new HashMap<>();
                for (Map<String, Object> row : data) {
                    Integer memberId = toInteger(row == null ? null : row.get("memberId"));
                    if (memberId == null) {
                        continue;
                    }
                    Boolean ok = memberOkCache.get(memberId);
                    if (ok == null) {
                        ok = isMemberAccessible(memberId, allowedInstitutionIds);
                        memberOkCache.put(memberId, ok);
                    }
                    if (ok) {
                        filtered.add(row);
                    }
                }
                data = filtered;
            }
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/messages")
    public Result messages(Integer sessionId) {
        if (sessionId == null) {
            return new Result(false, "会话ID不能为空");
        }
        try {
            if (findAllowedManagerSession(currentUsername(), sessionId) == null) {
                return new Result(false, "无权限访问该机构数据");
            }
            List<Map<String, Object>> data = consultService.listMessages(sessionId);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/reply")
    public Result reply(@RequestBody Map<String, Object> payload) {
        try {
            Integer sessionId = payload.get("sessionId") == null ? null : Integer.valueOf(String.valueOf(payload.get("sessionId")));
            String content = payload.get("content") == null ? "" : String.valueOf(payload.get("content"));
            if (sessionId == null) {
                return new Result(false, "会话ID不能为空");
            }
            String username = currentUsername();
            if (findAllowedManagerSession(username, sessionId) == null) {
                return new Result(false, "无权限访问该机构数据");
            }
            consultService.sendMessage(sessionId, "MANAGER", null, username, content);
            return new Result(true, "回复成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "回复失败");
        }
    }

    @RequestMapping("/markRead")
    public Result markRead(Integer sessionId) {
        if (sessionId == null) {
            return new Result(false, "会话ID不能为空");
        }
        try {
            if (findAllowedManagerSession(currentUsername(), sessionId) == null) {
                return new Result(false, "无权限访问该机构数据");
            }
            consultService.markMessagesRead(sessionId, "MANAGER");
            return new Result(true, "更新成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "更新失败");
        }
    }

    @RequestMapping("/close")
    public Result close(Integer sessionId) {
        if (sessionId == null) {
            return new Result(false, "会话ID不能为空");
        }
        try {
            if (findAllowedManagerSession(currentUsername(), sessionId) == null) {
                return new Result(false, "无权限访问该机构数据");
            }
            consultService.closeSession(sessionId);
            return new Result(true, "会话已关闭");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "关闭失败");
        }
    }

    private Map<String, Object> findAllowedManagerSession(String username, Integer sessionId) {
        if (sessionId == null) {
            return null;
        }
        List<Integer> allowedInstitutionIds = institutionScopeHelper.getAllowedInstitutionIdsOrNull();
        if (username == null || username.trim().isEmpty()) {
            return null;
        }
        List<Map<String, Object>> sessions = listSessionsForCurrentManager(username.trim());
        if (sessions == null) {
            return null;
        }
        for (Map<String, Object> row : sessions) {
            Integer id = toInteger(row == null ? null : row.get("id"));
            if (id == null || !sessionId.equals(id)) {
                continue;
            }
            if (allowedInstitutionIds == null) {
                return row;
            }
            Integer memberId = toInteger(row.get("memberId"));
            return isMemberAccessible(memberId, allowedInstitutionIds) ? row : null;
        }
        return null;
    }

    private List<Map<String, Object>> listSessionsForCurrentManager(String username) {
        if (username == null || username.trim().isEmpty()) {
            return new ArrayList<>();
        }
        List<Integer> allowedInstitutionIds = institutionScopeHelper.getAllowedInstitutionIdsOrNull();
        if (allowedInstitutionIds == null && "admin".equalsIgnoreCase(username.trim())) {
            List<Map<String, Object>> rows = consultService.listManagerSessions(null);
            return rows == null ? new ArrayList<>() : rows;
        }
        LinkedHashMap<Integer, Map<String, Object>> merged = new LinkedHashMap<>();
        for (String alias : managerAliases(username.trim())) {
            List<Map<String, Object>> rows = consultService.listManagerSessions(alias);
            if (rows == null) {
                continue;
            }
            for (Map<String, Object> row : rows) {
                Integer id = toInteger(row == null ? null : row.get("id"));
                if (id == null || merged.containsKey(id)) {
                    continue;
                }
                merged.put(id, row);
            }
        }
        return new ArrayList<>(merged.values());
    }

    private List<String> managerAliases(String username) {
        List<String> aliases = new ArrayList<>();
        aliases.add(username);
        if ("admin".equalsIgnoreCase(username)) {
            aliases.add("管理员");
            aliases.add("健康管理师");
        } else if ("管理员".equals(username) || "健康管理师".equals(username)) {
            aliases.add("admin");
        }
        return aliases;
    }

    private boolean isMemberAccessible(Integer memberId, List<Integer> allowedInstitutionIds) {
        if (allowedInstitutionIds == null) {
            return true;
        }
        if (memberId == null) {
            return false;
        }
        if (allowedInstitutionIds.isEmpty()) {
            return false;
        }
        try {
            List<Order> orders = orderService.findByMemberIdWithCondition(memberId);
            if (orders == null || orders.isEmpty()) {
                return false;
            }
            for (Order o : orders) {
                if (o != null && o.getAddress_id() != null && allowedInstitutionIds.contains(o.getAddress_id())) {
                    return true;
                }
            }
            return false;
        } catch (Exception ignored) {
            return false;
        }
    }

    private Integer toInteger(Object v) {
        if (v == null) {
            return null;
        }
        if (v instanceof Integer) {
            return (Integer) v;
        }
        try {
            return Integer.parseInt(String.valueOf(v));
        } catch (Exception ignored) {
            return null;
        }
    }

    private String currentUsername() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof User) {
            return ((User) principal).getUsername();
        }
        return String.valueOf(principal);
    }
}
