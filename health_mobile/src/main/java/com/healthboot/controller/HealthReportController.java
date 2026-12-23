package com.healthboot.controller;

import com.healthboot.entity.Result;
import com.healthboot.pojo.HealthReport;
import com.healthboot.pojo.HealthReportItem;
import com.healthboot.pojo.HealthReportVersion;
import com.healthboot.pojo.Member;
import com.healthboot.service.ReportService;
import com.healthboot.service.OrderService;
import com.healthboot.service.SystemSettingService;
import com.healthboot.utils.DateUtils;
import org.apache.dubbo.config.annotation.Reference;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import net.sf.jasperreports.engine.JREmptyDataSource;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import org.springframework.core.io.ClassPathResource;

@RestController
@RequestMapping("/health_report")
public class HealthReportController {

    @Reference
    private ReportService reportService;

    @Reference
    private OrderService orderService;

    @Reference(check = false)
    private SystemSettingService systemSettingService;

    @RequestMapping("/myList")
    public Result myList(String startDate,
                         String endDate,
                         String institutionName,
                         String keyword,
                         String reportStatus,
                         HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        try {
            List<HealthReport> reports = reportService.findHealthReports(member.getId(), startDate, endDate, institutionName, keyword, reportStatus);
            return new Result(true, "查询成功", reports);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/detail")
    public Result detail(Integer reportId, HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        try {
            HealthReport report = reportService.getHealthReportDetail(reportId, member.getId(), true);
            if (report == null) {
                return new Result(false, "报告不存在");
            }
            return new Result(true, "查询成功", report);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/versions")
    public Result versions(Integer reportId, HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        try {
            HealthReport report = reportService.getHealthReportDetail(reportId, member.getId(), false);
            if (report == null) {
                return new Result(false, "报告不存在");
            }
            List<HealthReportVersion> versions = reportService.findHealthReportVersions(reportId);
            return new Result(true, "查询成功", versions);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/items")
    public Result items(Integer reportId, HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        if (reportId == null) {
            return new Result(false, "reportId不能为空");
        }
        try {
            List<HealthReportItem> items = reportService.findHealthReportItems(reportId, member.getId());
            return new Result(true, "查询成功", items);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    private Member getCurrentMember(HttpServletRequest request) {
        return (Member) request.getSession().getAttribute("MemberMessage");
    }

    @RequestMapping("/trend")
    public Result trend(String startDate,
                        String endDate,
                        String institutionName,
                        String patientIdCard,
                        HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        try {
            String start = startDate == null || startDate.trim().isEmpty() ? "1970-01-01" : startDate.trim();
            String end = endDate == null || endDate.trim().isEmpty()
                    ? DateUtils.parseDate2String(new Date())
                    : endDate.trim();
            List<Map<String, Object>> data = reportService.findHealthReportTrend(member.getId(), patientIdCard, start, end, institutionName);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/indicatorOptions")
    public Result indicatorOptions(String startDate,
                                   String endDate,
                                   String institutionName,
                                   String patientIdCard,
                                   HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        try {
            String start = startDate == null || startDate.trim().isEmpty() ? "1970-01-01" : startDate.trim();
            String end = endDate == null || endDate.trim().isEmpty()
                    ? DateUtils.parseDate2String(new Date())
                    : endDate.trim();
            List<Map<String, Object>> data = reportService.findHealthReportIndicatorOptions(member.getId(), patientIdCard, start, end, institutionName);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/indicatorTrend")
    public Result indicatorTrend(String indicatorCode,
                                 String startDate,
                                 String endDate,
                                 String institutionName,
                                 String patientIdCard,
                                 HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        if (indicatorCode == null || indicatorCode.trim().isEmpty()) {
            return new Result(false, "indicatorCode不能为空");
        }
        try {
            String start = startDate == null || startDate.trim().isEmpty() ? "1970-01-01" : startDate.trim();
            String end = endDate == null || endDate.trim().isEmpty()
                    ? DateUtils.parseDate2String(new Date())
                    : endDate.trim();
            List<Map<String, Object>> data = reportService.findHealthReportIndicatorTrend(member.getId(), patientIdCard, indicatorCode, start, end, institutionName);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/compare")
    public Result compare(Integer reportId, Integer baseReportId, HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        if (reportId == null) {
            return new Result(false, "reportId不能为空");
        }
        try {
            Map<String, Object> data = buildCompareData(member, reportId, baseReportId);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, e.getMessage() == null ? "查询失败" : e.getMessage());
        }
    }

    @RequestMapping("/recheckAdvice")
    public Result recheckAdvice(Integer reportId, HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        if (reportId == null) {
            return new Result(false, "reportId不能为空");
        }
        try {
            HealthReport report = reportService.getHealthReportDetail(reportId, member.getId(), false);
            if (report == null) {
                return new Result(false, "报告不存在");
            }
            List<HealthReportItem> items = reportService.findHealthReportItems(reportId, member.getId());
            return new Result(true, "查询成功", buildRecheckAdvice(report, items));
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/accessLogs")
    public Result accessLogs(Integer reportId, HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        if (reportId == null) {
            return new Result(false, "reportId不能为空");
        }
        try {
            HealthReport report = reportService.getHealthReportDetail(reportId, member.getId(), false);
            if (report == null) {
                return new Result(false, "报告不存在");
            }
            List<Map<String, Object>> allLogs = reportService.listHealthReportAccessLogs(reportId, null);
            List<Map<String, Object>> data = new ArrayList<>();
            if (allLogs != null) {
                for (Map<String, Object> row : allLogs) {
                    if (row == null) {
                        continue;
                    }
                    Integer logMemberId = toInteger(row.get("memberId"));
                    String role = row.get("role") == null ? "" : String.valueOf(row.get("role")).trim();
                    if (logMemberId != null && member.getId().equals(logMemberId)) {
                        data.add(row);
                    } else if (logMemberId == null && "MEMBER".equalsIgnoreCase(role)) {
                        data.add(row);
                    }
                    if (data.size() >= 20) {
                        break;
                    }
                }
            }
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/share")
    public Result share(Integer reportId, HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        if (reportId == null) {
            return new Result(false, "reportId不能为空");
        }
        try {
            HealthReport report = reportService.getHealthReportDetail(reportId, member.getId(), false);
            if (report == null) {
                return new Result(false, "报告不存在");
            }
            reportService.logHealthReportAccess(reportId,
                    member.getId(),
                    member.getPhoneNumber(),
                    "MEMBER",
                    "SHARE",
                    "MOBILE",
                    "share-from-mobile");
            Map<String, Object> data = new HashMap<>();
            data.put("shareTitle", "体检报告分享");
            data.put("shareText", "报告编号：" + (report.getReportNo() == null ? reportId : report.getReportNo()) + "，查看体检结果请进入系统详情页。");
            data.put("shareUrl", "/pages/health_report_detail.html?reportId=" + reportId);
            data.put("pdfUrl", "/health_report/pdf?reportId=" + reportId + "&download=1");
            return new Result(true, "分享信息已生成", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "生成分享信息失败");
        }
    }

    @RequestMapping("/pdf")
    public void pdf(Integer reportId, Integer download, HttpServletRequest request, HttpServletResponse response) {
        Member member = getCurrentMember(request);
        if (member == null) {
            response.setStatus(401);
            return;
        }
        if (reportId == null) {
            response.setStatus(400);
            return;
        }
        try {
            HealthReport report = reportService.getHealthReportDetail(reportId, member.getId(), false);
            if (report == null) {
                response.setStatus(404);
                return;
            }

            ClassPathResource jrxml = new ClassPathResource("static/template/health_report.jrxml");
            JasperReport jasperReport = JasperCompileManager.compileReport(jrxml.getInputStream());

            Map<String, Object> params = new HashMap<>();
            params.put("reportNo", report.getReportNo());
            params.put("reportDate", report.getReportDate() == null ? "-" : DateUtils.parseDate2String(report.getReportDate()));
            params.put("institutionName", report.getInstitutionName());
            params.put("reportStatus", report.getReportStatus());
            params.put("riskLevel", report.getRiskLevel());
            params.put("abnormalCount", report.getAbnormalCount() == null ? 0 : report.getAbnormalCount());
            params.put("indicatorCount", report.getIndicatorCount() == null ? 0 : report.getIndicatorCount());
            params.put("keyIndicators", report.getKeyIndicators());
            params.put("overallSummary", report.getOverallSummary());
            params.put("abnormalSummary", report.getAbnormalSummary());
            params.put("publishedBy", report.getPublishedBy() == null ? "未发布" : report.getPublishedBy());
            params.put("publishedTime", report.getPublishedTime() == null ? "-" : DateUtils.parseDate2String(report.getPublishedTime(), "yyyy-MM-dd HH:mm:ss"));
            params.put("queryCount", report.getQueryCount() == null ? 0 : report.getQueryCount());
            params.put("versionNo", report.getVersionNo() == null ? 1 : report.getVersionNo());
            String wmReportNo = report.getReportNo() == null ? String.valueOf(reportId) : report.getReportNo();
            String defaultTpl = "仅供演示｜${reportNo}｜${memberPhone}｜${now}";
            String tpl = defaultTpl;
            try {
                if (systemSettingService != null) {
                    boolean isDownloadWm = download != null && download == 1;
                    String baseTpl = systemSettingService.getValue("WATERMARK_MOBILE_PDF_TEMPLATE", defaultTpl);
                    String key = isDownloadWm ? "WATERMARK_MOBILE_PDF_DOWNLOAD_TEMPLATE" : "WATERMARK_MOBILE_PDF_INLINE_TEMPLATE";
                    tpl = systemSettingService.getValue(key, baseTpl);
                }
            } catch (Exception ignored) {
                tpl = defaultTpl;
            }
            String nowText = DateUtils.parseDate2String(new Date(), "yyyy-MM-dd HH:mm");
            params.put("watermarkText", renderWatermark(tpl, wmReportNo, member.getPhoneNumber(), nowText));

            // A8: audit/signature info (for PDF display)
            Map<String, Object> audit = null;
            try {
                audit = reportService.getLatestHealthReportAudit(reportId);
            } catch (Exception ignored) {
            }
            String auditStatus = audit == null ? null : toText(audit.get("auditStatus"), null);
            String auditStatusText;
            if ("APPROVED".equalsIgnoreCase(auditStatus)) {
                auditStatusText = "已通过";
            } else if ("REJECTED".equalsIgnoreCase(auditStatus)) {
                auditStatusText = "已驳回";
            } else if ("PENDING".equalsIgnoreCase(auditStatus)) {
                auditStatusText = "待审核";
            } else {
                auditStatusText = "未审核";
            }
            params.put("auditStatusText", auditStatusText);
            params.put("auditAuditor", audit == null ? "-" : toText(audit.get("auditor"), "-"));
            params.put("auditSignature", audit == null ? "-" : toText(audit.get("signature"), "-"));
            String auditTimeText = "-";
            if (audit != null) {
                Object auditTime = audit.get("auditTime");
                if (auditTime instanceof Date) {
                    auditTimeText = DateUtils.parseDate2String((Date) auditTime, "yyyy-MM-dd HH:mm:ss");
                } else {
                    auditTimeText = toText(auditTime, "-");
                }
            }
            params.put("auditTime", auditTimeText);

            // A5: advice tail (audit required)
            Map<String, Object> advice = null;
            try {
                if (report.getOrderId() != null) {
                    advice = orderService.findAllDataByOrderId(report.getOrderId());
                }
            } catch (Exception ignored) {
            }
            String suggestionStatus = advice == null ? null : toText(advice.get("suggestionStatus"), null);
            boolean approved = suggestionStatus == null || suggestionStatus.isEmpty() || "APPROVED".equalsIgnoreCase(suggestionStatus);
            String adviceStatusText;
            if (approved) {
                adviceStatusText = "已通过";
            } else if ("REJECTED".equalsIgnoreCase(suggestionStatus)) {
                adviceStatusText = "已驳回";
            } else {
                adviceStatusText = "待审核";
            }
            params.put("adviceStatusText", adviceStatusText);
            if (approved) {
                params.put("adviceHealthName", advice == null ? "" : toText(advice.get("healthName"), ""));
                params.put("adviceSuggestion", advice == null ? "" : toText(advice.get("suggestion"), ""));
                params.put("adviceSport", advice == null ? "" : toText(advice.get("sport"), ""));
                params.put("adviceFood", advice == null ? "" : toText(advice.get("food"), ""));
            } else if ("REJECTED".equalsIgnoreCase(suggestionStatus)) {
                params.put("adviceHealthName", "-");
                params.put("adviceSuggestion", "建议已驳回：" + toText(advice == null ? null : advice.get("suggestionAuditRemark"), "未填写原因"));
                params.put("adviceSport", "");
                params.put("adviceFood", "");
            } else {
                params.put("adviceHealthName", "-");
                params.put("adviceSuggestion", "建议审核中，暂不展示。");
                params.put("adviceSport", "");
                params.put("adviceFood", "");
            }

            boolean isDownload = download != null && download == 1;
            try {
                reportService.logHealthReportAccess(reportId,
                        member.getId(),
                        member.getPhoneNumber(),
                        "MEMBER",
                        isDownload ? "PDF_DOWNLOAD" : "PDF_INLINE",
                        "MOBILE",
                        "ip=" + request.getRemoteAddr() + "; ua=" + toText(request.getHeader("User-Agent"), ""));
            } catch (Exception ignored) {
            }

            JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, params, new JREmptyDataSource(1));

            response.setContentType("application/pdf");
            String filename = "health-report-" + (report.getReportNo() == null ? reportId : report.getReportNo()) + ".pdf";
            response.setHeader("Content-Disposition", (isDownload ? "attachment" : "inline") + "; filename=" + filename);
            ServletOutputStream out = response.getOutputStream();
            JasperExportManager.exportReportToPdfStream(jasperPrint, out);
            out.flush();
        } catch (Exception e) {
            e.printStackTrace();
            response.setStatus(500);
        }
    }

    private String toText(Object value, String defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        String s = String.valueOf(value);
        if (s == null) {
            return defaultValue;
        }
        s = s.trim();
        if (s.isEmpty() || "null".equalsIgnoreCase(s)) {
            return defaultValue;
        }
        return s;
    }

    private String renderWatermark(String tpl, String reportNo, String memberPhone, String now) {
        String t = tpl == null ? "" : tpl;
        String out = t.replace("${reportNo}", reportNo == null ? "" : reportNo)
                .replace("${memberPhone}", memberPhone == null ? "" : memberPhone)
                .replace("${now}", now == null ? "" : now);
        // 清理未被替换的占位符，避免出现 ${xxx}
        return out.replaceAll("\\$\\{[^}]+}", "");
    }

    private Map<String, Object> buildCompareData(Member member, Integer reportId, Integer baseReportId) {
        HealthReport current = reportService.getHealthReportDetail(reportId, member.getId(), false);
        if (current == null) {
            throw new IllegalArgumentException("报告不存在");
        }
        List<HealthReport> scopeReports = resolvePatientScopeReports(member, current);
        HealthReport base = null;
        if (baseReportId != null) {
            base = reportService.getHealthReportDetail(baseReportId, member.getId(), false);
        } else if (scopeReports != null) {
            for (HealthReport item : scopeReports) {
                if (item == null || item.getId() == null || item.getId().equals(reportId)) {
                    continue;
                }
                Date currentDate = current.getReportDate() == null ? current.getCreatedTime() : current.getReportDate();
                Date itemDate = item.getReportDate() == null ? item.getCreatedTime() : item.getReportDate();
                if (currentDate != null && itemDate != null && itemDate.after(currentDate)) {
                    continue;
                }
                base = item;
                break;
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("currentReport", current);
        result.put("baseReport", base);
        if (base == null) {
            result.put("items", Collections.emptyList());
            result.put("summary", buildCompareSummary(0, 0, 0));
            return result;
        }

        List<HealthReportItem> currentItems = reportService.findHealthReportItems(reportId, member.getId());
        List<HealthReportItem> baseItems = reportService.findHealthReportItems(base.getId(), member.getId());
        Map<String, HealthReportItem> currentMap = buildItemMap(currentItems);
        Map<String, HealthReportItem> baseMap = buildItemMap(baseItems);

        List<Map<String, Object>> compareItems = new ArrayList<>();
        int improveCount = 0;
        int stableCount = 0;
        int worsenCount = 0;
        for (Map.Entry<String, HealthReportItem> entry : currentMap.entrySet()) {
            if (entry == null || entry.getValue() == null) {
                continue;
            }
            HealthReportItem currentItem = entry.getValue();
            HealthReportItem baseItem = baseMap.get(entry.getKey());
            if (baseItem == null) {
                continue;
            }
            double baseSeverity = calcSeverity(baseItem);
            double currentSeverity = calcSeverity(currentItem);
            String trend;
            if (currentSeverity < baseSeverity) {
                trend = "改善";
                improveCount++;
            } else if (currentSeverity > baseSeverity) {
                trend = "恶化";
                worsenCount++;
            } else {
                trend = "持平";
                stableCount++;
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("indicatorCode", currentItem.getIndicatorCode());
            row.put("indicatorName", currentItem.getIndicatorName());
            row.put("unit", currentItem.getUnit());
            row.put("baseValue", formatIndicatorValue(baseItem));
            row.put("currentValue", formatIndicatorValue(currentItem));
            row.put("baseStatus", baseSeverity > 0 ? "异常" : "正常");
            row.put("currentStatus", currentSeverity > 0 ? "异常" : "正常");
            row.put("trend", trend);
            row.put("deltaText", buildDeltaText(baseItem, currentItem));
            compareItems.add(row);
        }
        result.put("items", compareItems);
        result.put("summary", buildCompareSummary(improveCount, stableCount, worsenCount));
        return result;
    }

    private Map<String, Object> buildRecheckAdvice(HealthReport report, List<HealthReportItem> items) {
        Map<String, Object> result = new LinkedHashMap<>();
        Map<String, Object> groups = new LinkedHashMap<>();
        groups.put("highRisk", new ArrayList<Map<String, Object>>());
        groups.put("mediumRisk", new ArrayList<Map<String, Object>>());
        groups.put("attention", new ArrayList<Map<String, Object>>());
        List<Map<String, Object>> adviceItems = new ArrayList<>();
        if (items != null) {
            for (HealthReportItem item : items) {
                if (item == null || item.getIsAbnormal() == null || item.getIsAbnormal() != 1) {
                    continue;
                }
                String level = resolveRiskLevel(item, report == null ? null : report.getRiskLevel());
                Map<String, Object> advice = buildAdviceItem(item, level);
                adviceItems.add(advice);
                ((List<Map<String, Object>>) groups.get(level)).add(advice);
            }
        }
        result.put("groups", groups);
        result.put("adviceItems", adviceItems);
        result.put("summary", adviceItems.isEmpty() ? "本次报告未发现需要重点复查的异常指标。" : "已根据异常指标生成复查建议，可按风险等级优先处理。");
        return result;
    }

    private List<HealthReport> resolvePatientScopeReports(Member member, HealthReport current) {
        if (member == null || member.getId() == null || current == null) {
            return Collections.emptyList();
        }
        String patientIdCard = "";
        try {
            if (current.getOrderId() != null) {
                Map orderDetail = orderService.findDetailForMember(member.getId(), current.getOrderId());
                patientIdCard = orderDetail == null || orderDetail.get("patientIdCard") == null ? "" : String.valueOf(orderDetail.get("patientIdCard")).trim();
            }
        } catch (Exception ignored) {
            patientIdCard = "";
        }
        if (!patientIdCard.isEmpty()) {
            return reportService.findHealthReportsByPatient(member.getId(), patientIdCard, null, null, null, null, "PUBLISHED");
        }
        return reportService.findHealthReports(member.getId(), null, null, null, null, "PUBLISHED");
    }

    private Map<String, HealthReportItem> buildItemMap(List<HealthReportItem> items) {
        Map<String, HealthReportItem> result = new LinkedHashMap<>();
        if (items == null) {
            return result;
        }
        for (HealthReportItem item : items) {
            if (item == null) {
                continue;
            }
            String code = item.getIndicatorCode();
            if (code == null || code.trim().isEmpty()) {
                code = item.getIndicatorName();
            }
            if (code == null || code.trim().isEmpty()) {
                continue;
            }
            result.put(code.trim(), item);
        }
        return result;
    }

    private Map<String, Object> buildCompareSummary(int improveCount, int stableCount, int worsenCount) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("improveCount", improveCount);
        summary.put("stableCount", stableCount);
        summary.put("worsenCount", worsenCount);
        return summary;
    }

    private String resolveRiskLevel(HealthReportItem item, String reportRiskLevel) {
        double severity = calcSeverity(item);
        String reportRisk = reportRiskLevel == null ? "" : reportRiskLevel;
        if (severity >= 0.2 || reportRisk.contains("高")) {
            return "highRisk";
        }
        if (severity >= 0.1 || reportRisk.contains("中")) {
            return "mediumRisk";
        }
        return "attention";
    }

    private Map<String, Object> buildAdviceItem(HealthReportItem item, String level) {
        Map<String, Object> advice = new LinkedHashMap<>();
        String indicatorName = item.getIndicatorName() == null ? "异常指标" : item.getIndicatorName();
        String indicatorCode = item.getIndicatorCode() == null ? "" : item.getIndicatorCode().toUpperCase();
        String indicatorText = indicatorName + " " + formatIndicatorValue(item) + (item.getUnit() == null ? "" : (" " + item.getUnit()));
        String department = "健康管理科";
        String followupTime = "1个月内复查";
        String note = "保持清淡饮食和规律作息，并结合健康管理师建议继续观察。";
        if (indicatorCode.contains("BP") || indicatorName.contains("血压")) {
            department = "心血管内科";
            followupTime = "1-2周内复查";
            note = "建议连续监测晨晚血压，减少高盐饮食，必要时携带历史血压记录复诊。";
        } else if (indicatorCode.contains("GLU") || indicatorName.contains("血糖")) {
            department = "内分泌科";
            followupTime = "2周内复查";
            note = "建议控制精制糖和夜宵摄入，记录空腹血糖变化，必要时补充糖化血红蛋白检查。";
        } else if (indicatorCode.contains("TC") || indicatorName.contains("胆固醇") || indicatorName.contains("血脂")) {
            department = "心血管内科";
            followupTime = "1个月内复查";
            note = "建议减少高脂饮食并坚持有氧运动，结合肝功能与血脂全套结果综合评估。";
        } else if (indicatorCode.contains("BMI") || indicatorName.contains("体重")) {
            department = "营养科";
            followupTime = "1个月内复评";
            note = "建议记录体重、腰围和运动频次，执行饮食干预计划后再次评估。";
        }
        advice.put("indicatorCode", indicatorCode);
        advice.put("indicatorName", indicatorName);
        advice.put("value", indicatorText);
        advice.put("level", level);
        advice.put("department", department);
        advice.put("followupTime", followupTime);
        advice.put("note", note);
        return advice;
    }

    private double calcSeverity(HealthReportItem item) {
        if (item == null || item.getValueNum() == null || item.getRefMin() == null || item.getRefMax() == null) {
            return 0;
        }
        double value = item.getValueNum();
        double refMin = item.getRefMin();
        double refMax = item.getRefMax();
        double refSpan = Math.max(1d, Math.abs(refMax - refMin));
        if (value < refMin) {
            return Math.abs(refMin - value) / refSpan;
        }
        if (value > refMax) {
            return Math.abs(value - refMax) / refSpan;
        }
        return 0;
    }

    private String formatIndicatorValue(HealthReportItem item) {
        if (item == null) {
            return "-";
        }
        if (item.getValueNum() != null) {
            return String.valueOf(item.getValueNum());
        }
        if (item.getValueText() != null && !item.getValueText().trim().isEmpty()) {
            return item.getValueText().trim();
        }
        return "-";
    }

    private String buildDeltaText(HealthReportItem baseItem, HealthReportItem currentItem) {
        if (baseItem == null || currentItem == null || baseItem.getValueNum() == null || currentItem.getValueNum() == null) {
            return "趋势信息不足";
        }
        double delta = currentItem.getValueNum() - baseItem.getValueNum();
        if (Math.abs(delta) < 0.0001d) {
            return "较上次无明显变化";
        }
        return (delta > 0 ? "较上次上升 " : "较上次下降 ") + String.format(java.util.Locale.US, "%.2f", Math.abs(delta));
    }

    private Integer toInteger(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Integer) {
            return (Integer) value;
        }
        try {
            return Integer.valueOf(String.valueOf(value).trim());
        } catch (Exception ignored) {
            return null;
        }
    }
}
