package com.healthboot.controller;

import com.healthboot.entity.Result;
import com.healthboot.pojo.Member;
import com.healthboot.service.ReportInterpretationService;
import org.apache.dubbo.config.annotation.Reference;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

/**
 * B5：体检报告解读与反馈（移动端）
 */
@RestController
@RequestMapping("/report_interpretation")
public class ReportInterpretationController {

    @Reference
    private ReportInterpretationService reportInterpretationService;

    @RequestMapping("/detail")
    public Result detail(Integer reportId, HttpServletRequest request) {
        Member member = (Member) request.getSession().getAttribute("MemberMessage");
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        if (reportId == null) {
            return new Result(false, "reportId不能为空");
        }
        try {
            Map<String, Object> data = reportInterpretationService.detailForMember(reportId, member.getId());
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, e.getMessage() == null ? "查询失败" : e.getMessage());
        }
    }

    @RequestMapping("/reply")
    public Result reply(@RequestBody Map<String, Object> payload, HttpServletRequest request) {
        Member member = (Member) request.getSession().getAttribute("MemberMessage");
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        if (payload == null || payload.get("reportId") == null) {
            return new Result(false, "reportId不能为空");
        }
        try {
            Integer reportId = Integer.valueOf(String.valueOf(payload.get("reportId")));
            String content = payload.get("content") == null ? "" : String.valueOf(payload.get("content"));
            reportInterpretationService.addMemberReply(reportId, member.getId(), content);
            return new Result(true, "反馈成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, e.getMessage() == null ? "反馈失败" : e.getMessage());
        }
    }
}

