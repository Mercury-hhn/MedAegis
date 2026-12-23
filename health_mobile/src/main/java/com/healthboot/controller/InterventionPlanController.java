package com.healthboot.controller;

import com.healthboot.entity.Result;
import com.healthboot.pojo.InterventionPlanRecord;
import com.healthboot.pojo.Member;
import com.healthboot.service.Intervention_controlService;
import org.apache.dubbo.config.annotation.Reference;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/intervention_plan")
public class InterventionPlanController {

    @Reference
    private Intervention_controlService interventionControlService;

    @RequestMapping("/latest")
    public Result latest(HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        try {
            InterventionPlanRecord latest = interventionControlService.findLatestRecord(member.getId());
            return new Result(true, "查询成功", latest);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/history")
    public Result history(HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        try {
            List<InterventionPlanRecord> history = interventionControlService.findRecordHistory(member.getId());
            return new Result(true, "查询成功", history);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/feedback")
    public Result feedback(@RequestBody Map<String, Object> payload, HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        try {
            Integer recordId = payload.get("recordId") == null ? null : Integer.valueOf(String.valueOf(payload.get("recordId")));
            String confirmStatus = payload.get("confirmStatus") == null ? null : String.valueOf(payload.get("confirmStatus"));
            String feedbackText = payload.get("feedbackText") == null ? "" : String.valueOf(payload.get("feedbackText"));
            interventionControlService.submitMemberFeedback(member.getId(), recordId, confirmStatus, feedbackText);
            return new Result(true, "反馈提交成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "反馈提交失败");
        }
    }

    private Member getCurrentMember(HttpServletRequest request) {
        return (Member) request.getSession().getAttribute("MemberMessage");
    }
}
