package com.healthboot.controller;

import com.healthboot.entity.Result;
import com.healthboot.pojo.Member;
import com.healthboot.service.MemberFeedbackService;
import org.apache.dubbo.config.annotation.Reference;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

@RestController
@RequestMapping("/feedback")
public class MemberFeedbackController {

    @Reference
    private MemberFeedbackService memberFeedbackService;

    @RequestMapping("/detail")
    public Result detail(String bizType, Integer bizId, HttpServletRequest request) {
        Member member = (Member) request.getSession().getAttribute("MemberMessage");
        if (member == null || member.getId() == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        if (bizId == null) {
            return new Result(false, "bizId不能为空");
        }
        try {
            Map<String, Object> data = memberFeedbackService.detail(member.getId(), bizType, bizId);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, e.getMessage() == null ? "查询失败" : e.getMessage());
        }
    }

    @RequestMapping("/save")
    public Result save(@RequestBody Map<String, Object> payload, HttpServletRequest request) {
        Member member = (Member) request.getSession().getAttribute("MemberMessage");
        if (member == null || member.getId() == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        if (payload == null) {
            return new Result(false, "参数不能为空");
        }
        try {
            String bizType = payload.get("bizType") == null ? null : String.valueOf(payload.get("bizType"));
            Integer bizId = payload.get("bizId") == null ? null : Integer.valueOf(String.valueOf(payload.get("bizId")));
            Integer score = payload.get("score") == null ? null : Integer.valueOf(String.valueOf(payload.get("score")));
            String comment = payload.get("comment") == null ? "" : String.valueOf(payload.get("comment"));
            memberFeedbackService.saveOrUpdate(member.getId(), bizType, bizId, score, comment);
            return new Result(true, "评价已保存");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, e.getMessage() == null ? "保存失败" : e.getMessage());
        }
    }
}
