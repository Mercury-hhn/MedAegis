package com.healthboot.controller;

import com.healthboot.entity.PageResult;
import com.healthboot.entity.Result;
import com.healthboot.pojo.Member;
import com.healthboot.service.MessageService;
import org.apache.dubbo.config.annotation.Reference;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/message")
public class MessageController {

    @Reference
    private MessageService messageService;

    @RequestMapping("/myList")
    public Result myList(Integer page,
                         Integer pageSize,
                         Boolean onlyUnread,
                         String category,
                         HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        try {
            PageResult data = messageService.myList(member.getId(), page, pageSize, onlyUnread, category);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/unreadCount")
    public Result unreadCount(String category, HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        try {
            Integer count = messageService.unreadCount(member.getId(), category);
            return new Result(true, "查询成功", count);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/markRead")
    public Result markRead(Integer messageId, HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        if (messageId == null) {
            return new Result(false, "messageId不能为空");
        }
        try {
            messageService.markRead(member.getId(), messageId);
            return new Result(true, "已读状态更新成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "更新失败");
        }
    }

    @RequestMapping("/markAllRead")
    public Result markAllRead(String category, HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        try {
            messageService.markAllRead(member.getId(), category);
            return new Result(true, "全部已读成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "更新失败");
        }
    }

    @RequestMapping("/clearRead")
    public Result clearRead(String category, HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        try {
            int deleted = messageService.clearRead(member.getId(), category);
            return new Result(true, "清理成功", deleted);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "清理失败");
        }
    }

    private Member getCurrentMember(HttpServletRequest request) {
        return (Member) request.getSession().getAttribute("MemberMessage");
    }
}
