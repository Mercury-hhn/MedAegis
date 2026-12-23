package com.healthboot.controller;

import com.healthboot.dto.AiFollowupScriptResponse;
import com.healthboot.dto.AiHealthChatResponse;
import com.healthboot.entity.Result;
import com.healthboot.pojo.HealthReport;
import com.healthboot.pojo.Member;
import com.healthboot.service.AiAssistantService;
import com.healthboot.service.ReportService;
import org.apache.dubbo.config.annotation.Reference;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

@RestController
@RequestMapping("/ai")
public class AiAssistantController {

    @Reference
    private AiAssistantService aiAssistantService;

    @Reference
    private ReportService reportService;

    /**
     * 兼容原文本接口：自动传入当前会员与可选 reportId，内部走 V2 双向护栏、多期趋势与 RAG 溯源。
     */
    @RequestMapping("/chat")
    public Result chat(@RequestBody Map<String, Object> payload, HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        if (payload == null || payload.get("question") == null) {
            return new Result(false, "question不能为空");
        }
        try {
            String question = String.valueOf(payload.get("question"));
            Integer reportId = toInteger(payload.get("reportId"));
            String sessionId = payload.get("sessionId") == null ? null : String.valueOf(payload.get("sessionId"));
            boolean forceLocal = isLocalMode(payload.get("mode"));
            AiHealthChatResponse structured = aiAssistantService.healthChatStructured(
                    member.getId(), question, reportId, sessionId, forceLocal);
            String answer = structured == null ? "" : (structured.getRenderedText() != null ? structured.getRenderedText() : structured.getSummary());
            return new Result(true, "生成成功", answer);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "生成失败");
        }
    }

    /**
     * V2 结构化健康问答接口：返回完整 AiHealthChatResponse（供前端富卡片与离线 Eval 评测调用）。
     */
    @RequestMapping("/chat/structured")
    public Result chatStructured(@RequestBody Map<String, Object> payload, HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        if (payload == null || payload.get("question") == null) {
            return new Result(false, "question不能为空");
        }
        try {
            String question = String.valueOf(payload.get("question"));
            Integer reportId = toInteger(payload.get("reportId"));
            String sessionId = payload.get("sessionId") == null ? null : String.valueOf(payload.get("sessionId"));
            boolean forceLocal = isLocalMode(payload.get("mode"));
            boolean includeHistory = payload.get("includeHistory") == null
                    || Boolean.parseBoolean(String.valueOf(payload.get("includeHistory")));
            Integer effectiveMemberId = includeHistory ? member.getId() : null;
            AiHealthChatResponse structured = aiAssistantService.healthChatStructured(
                    effectiveMemberId, question, reportId, sessionId, forceLocal);
            return new Result(true, "生成成功", structured);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "生成失败");
        }
    }

    @RequestMapping("/followup")
    public Result followup(@RequestBody Map<String, Object> payload, HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        if (payload == null) {
            return new Result(false, "参数不能为空");
        }
        try {
            String goal = payload.get("goal") == null ? "" : String.valueOf(payload.get("goal"));
            Integer reportId = toInteger(payload.get("reportId"));
            String summary = buildReportSummary(reportId, member.getId());
            AiFollowupScriptResponse resp = aiAssistantService.generateFollowupScriptStructured(
                    member.getName(), goal, summary, member.getId());
            String script = resp == null ? "" : (resp.getRenderedText() != null ? resp.getRenderedText() : resp.getOpening());
            return new Result(true, "生成成功", script);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "生成失败");
        }
    }

    @RequestMapping("/followup/structured")
    public Result followupStructured(@RequestBody Map<String, Object> payload, HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        if (payload == null) {
            return new Result(false, "参数不能为空");
        }
        try {
            String goal = payload.get("goal") == null ? "" : String.valueOf(payload.get("goal"));
            Integer reportId = toInteger(payload.get("reportId"));
            String summary = buildReportSummary(reportId, member.getId());
            AiFollowupScriptResponse resp = aiAssistantService.generateFollowupScriptStructured(
                    member.getName(), goal, summary, member.getId());
            return new Result(true, "生成成功", resp);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "生成失败");
        }
    }

    private String buildReportSummary(Integer reportId, Integer memberId) {
        if (reportId == null || reportService == null) {
            return "";
        }
        HealthReport report = reportService.getHealthReportDetail(reportId, memberId, false);
        if (report == null) {
            return "";
        }
        return "风险等级：" + (report.getRiskLevel() == null ? "-" : report.getRiskLevel()) + "\n"
                + "关键指标：" + (report.getKeyIndicators() == null ? "" : report.getKeyIndicators()) + "\n"
                + "总评：" + (report.getOverallSummary() == null ? "" : report.getOverallSummary()) + "\n"
                + "异常摘要：" + (report.getAbnormalSummary() == null ? "" : report.getAbnormalSummary());
    }

    private Integer toInteger(Object value) {
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        if (text.isEmpty() || "null".equalsIgnoreCase(text)) {
            return null;
        }
        try {
            return Integer.valueOf(text);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private boolean isLocalMode(Object mode) {
        if (mode == null) {
            return false;
        }
        String text = String.valueOf(mode).trim();
        return "local".equalsIgnoreCase(text) || "rule".equalsIgnoreCase(text);
    }

    private Member getCurrentMember(HttpServletRequest request) {
        return (Member) request.getSession().getAttribute("MemberMessage");
    }
}
