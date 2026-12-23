package com.healthboot.controller;

import com.healthboot.entity.Result;
import com.healthboot.pojo.Member;
import com.healthboot.service.ConsultService;
import org.apache.dubbo.config.annotation.Reference;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/consult")
public class ConsultController {

    @Reference
    private ConsultService consultService;

    @RequestMapping("/openDefaultSession")
    public Result openDefaultSession(HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        try {
            Map<String, Object> data = consultService.openSession(member.getId(), null);
            return new Result(true, "会话已就绪", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "会话创建失败");
        }
    }

    @RequestMapping("/managerProfile")
    public Result managerProfile(HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        try {
            Map<String, Object> data = consultService.getManagerProfile(member.getId());
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/mySessions")
    public Result mySessions(HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        try {
            List<Map<String, Object>> data = consultService.listMemberSessions(member.getId());
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/messages")
    public Result messages(Integer sessionId, HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        if (sessionId == null) {
            return new Result(false, "会话ID不能为空");
        }
        try {
            if (!hasSession(member.getId(), sessionId)) {
                return new Result(false, "无权访问该会话");
            }
            List<Map<String, Object>> data = consultService.listMessages(sessionId);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/send")
    public Result send(@RequestBody Map<String, Object> payload, HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        try {
            Integer sessionId = payload.get("sessionId") == null ? null : Integer.valueOf(String.valueOf(payload.get("sessionId")));
            String content = payload.get("content") == null ? "" : String.valueOf(payload.get("content"));
            if (sessionId == null) {
                return new Result(false, "会话ID不能为空");
            }
            if (!hasSession(member.getId(), sessionId)) {
                return new Result(false, "无权访问该会话");
            }
            String priority = payload.get("priority") == null ? null : String.valueOf(payload.get("priority"));
            if (priority != null && priority.trim().length() > 0) {
                consultService.updateSessionPriority(sessionId, priority);
            }
            consultService.sendMessage(sessionId, "MEMBER", member.getId(), member.getName(), content);
            return new Result(true, "发送成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "发送失败");
        }
    }

    @RequestMapping("/markRead")
    public Result markRead(Integer sessionId, HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        if (sessionId == null) {
            return new Result(false, "会话ID不能为空");
        }
        try {
            if (!hasSession(member.getId(), sessionId)) {
                return new Result(false, "无权访问该会话");
            }
            consultService.markMessagesRead(sessionId, "MEMBER");
            return new Result(true, "已读状态更新成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "更新失败");
        }
    }

    private boolean hasSession(Integer memberId, Integer sessionId) {
        List<Map<String, Object>> sessions = consultService.listMemberSessions(memberId);
        for (Map<String, Object> session : sessions) {
            if (session == null || session.get("id") == null) {
                continue;
            }
            Integer currentSessionId = Integer.valueOf(String.valueOf(session.get("id")));
            if (sessionId.equals(currentSessionId)) {
                return true;
            }
        }
        return false;
    }

    private Member getCurrentMember(HttpServletRequest request) {
        return (Member) request.getSession().getAttribute("MemberMessage");
    }
}
