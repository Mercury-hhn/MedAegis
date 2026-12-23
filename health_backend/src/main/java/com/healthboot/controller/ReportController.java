package com.healthboot.controller;

import org.apache.dubbo.config.annotation.Reference;
import com.healthboot.constant.MessageConstant;
import com.healthboot.entity.Result;
import com.healthboot.pojo.HealthReport;
import com.healthboot.pojo.HealthReportVersion;
import com.healthboot.security.InstitutionScopeHelper;
import com.healthboot.service.OrderService;
import com.healthboot.service.ReportService;
import com.healthboot.service.SystemSettingService;
import com.healthboot.utils.DateUtils;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.JREmptyDataSource;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.core.io.ClassPathResource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;

import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.*;

@RestController
@RequestMapping("/report")
public class ReportController {
    @Reference
    private ReportService reportService;
    @Reference
    private SystemSettingService systemSettingService;
    @Reference
    private OrderService orderService;

    @Autowired
    private InstitutionScopeHelper institutionScopeHelper;

    //会员年龄分布
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    @RequestMapping("/getMemberAgeReport")
    public Result getMemberAgeReport() {
        try {
            Map<String, Object> data = reportService.getMemberAgeReport(institutionScopeHelper.getAllowedInstitutionIdsOrNull());
            return new Result(true, MessageConstant.GET_AGE_LIST_SUCCESS, data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.GET_AGE_LIST_FAIL);
        }
    }
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    @RequestMapping("/getPerosnCount")
    public Result getPerosnCount() {
        try {
            Map<String, Object> data = reportService.getPersonCount(institutionScopeHelper.getAllowedInstitutionIdsOrNull());
            return new Result(true, MessageConstant.GET_MEMBER_NUMBER_REPORT_SUCCESS, data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.GET_MEMBER_NUMBER_REPORT_FAIL);
        }
    }


    //会员数量折线图
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    @RequestMapping("/getMemberReport")
    public Result getMemberReport() {
        try {
            Map<String, List> map = new HashMap<>();
            //用于存储月份的集合
            List<String> months = new ArrayList<>();
            //获取日历对象,假设时间是现在
            Calendar calendar = Calendar.getInstance();
            //计算过去一年的十二个月
            calendar.add(Calendar.MONTH, -12);
            for (int i = 0; i < 12; i++) {
                //获取当前时间往后退一个月
                calendar.add(Calendar.MONTH, 1);
                Date date = calendar.getTime();
                months.add(new SimpleDateFormat("yyyy.MM").format(date));
            }
            map.put("months", months);
            //用于存储会员数量的集合
            List<Integer> memberCount = reportService.findMemberCountByMonths(months, institutionScopeHelper.getAllowedInstitutionIdsOrNull());
            map.put("memberCount", memberCount);
            return new Result(true, MessageConstant.GET_MEMBER_NUMBER_REPORT_SUCCESS, map);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.GET_MEMBER_NUMBER_REPORT_FAIL);
        }
    }

    //套餐预约占比饼形图
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    @RequestMapping("/getSetmealReport")
    public Result getSetmealReport() {
        try {
            //使用模拟数据测试使用什么样的java对象转为饼形图所需的json数据格式
            Map<String, Object> data = new HashMap<>();
            List<Map<String, Object>> setmealCount = reportService.findSetmealCount(institutionScopeHelper.getAllowedInstitutionIdsOrNull());
            data.put("setmealCount", setmealCount);
            List<String> setmealNames = new ArrayList<>();
            for (Map<String, Object> map : setmealCount) {
                //获取套餐名称
                String name = (String) map.get("name");
                setmealNames.add(name);
            }
            data.put("setmealNames", setmealNames);
            return new Result(true, MessageConstant.GET_SETMEAL_COUNT_REPORT_SUCCESS, data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.GET_SETMEAL_COUNT_REPORT_FAIL);
        }
    }

    //运营数据统计
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    @RequestMapping("/getBusinessReportData")
    public Result getBusinessReportData() {
        try {
            Map<String, Object> data = reportService.getBusinessReportData(institutionScopeHelper.getAllowedInstitutionIdsOrNull());
            return new Result(true, MessageConstant.GET_BUSINESS_REPORT_SUCCESS, data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.GET_BUSINESS_REPORT_FAIL);
        }
    }

    @RequestMapping("/health/generate")
    public Result generateHealthReport(@RequestBody Map<String, Object> formData) {
        try {
            Integer orderId = formData == null ? null : toInt(formData.get("orderId"));
            if (!isOrderAccessible(orderId, institutionScopeHelper.getAllowedInstitutionIdsOrNull())) {
                return new Result(false, "无权限访问该机构数据");
            }
            HealthReport report = reportService.generateHealthReport(formData);
            return new Result(true, "报告生成成功", report);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "报告生成失败: " + e.getMessage());
        }
    }

    @RequestMapping("/health/publish")
    public Result publishHealthReport(Integer reportId, String operator) {
        try {
            if (!isReportAccessible(reportId, institutionScopeHelper.getAllowedInstitutionIdsOrNull())) {
                return new Result(false, "无权限访问该机构数据");
            }
            reportService.publishHealthReport(reportId, operator);
            return new Result(true, "报告发布成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "报告发布失败: " + e.getMessage());
        }
    }

    @RequestMapping("/health/invalidate")
    public Result invalidateHealthReport(Integer reportId, String operator, String reason) {
        try {
            if (!isReportAccessible(reportId, institutionScopeHelper.getAllowedInstitutionIdsOrNull())) {
                return new Result(false, "无权限访问该机构数据");
            }
            reportService.invalidateHealthReport(reportId, operator, reason);
            return new Result(true, "报告作废成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "报告作废失败: " + e.getMessage());
        }
    }

    @RequestMapping("/health/resend")
    public Result resendHealthReport(Integer reportId, String operator) {
        try {
            if (!isReportAccessible(reportId, institutionScopeHelper.getAllowedInstitutionIdsOrNull())) {
                return new Result(false, "无权限访问该机构数据");
            }
            reportService.resendHealthReport(reportId, operator);
            return new Result(true, "报告重发成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "报告重发失败: " + e.getMessage());
        }
    }

    @RequestMapping("/health/list")
    public Result listHealthReports(Integer memberId,
                                    String startDate,
                                    String endDate,
                                    String institutionName,
                                    String keyword,
                                    String reportStatus) {
        try {
            List<HealthReport> reports = reportService.findHealthReports(memberId, startDate, endDate, institutionName, keyword, reportStatus);
            List<Integer> allowedInstitutionIds = institutionScopeHelper.getAllowedInstitutionIdsOrNull();
            if (allowedInstitutionIds != null) {
                Map<Integer, Boolean> orderOkCache = new HashMap<>();
                List<HealthReport> filtered = new ArrayList<>();
                if (reports != null) {
                    for (HealthReport r : reports) {
                        if (r == null) {
                            continue;
                        }
                        Integer orderId = r.getOrderId();
                        Boolean ok = orderOkCache.get(orderId);
                        if (ok == null) {
                            ok = isOrderAccessible(orderId, allowedInstitutionIds);
                            orderOkCache.put(orderId, ok);
                        }
                        if (ok) {
                            filtered.add(r);
                        }
                    }
                }
                reports = filtered;
            }
            return new Result(true, "查询成功", reports);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/health/detail")
    public Result healthReportDetail(Integer reportId, HttpServletRequest request) {
        try {
            HealthReport report = reportService.getHealthReportDetail(reportId, null, false);
            if (!isOrderAccessible(report == null ? null : report.getOrderId(), institutionScopeHelper.getAllowedInstitutionIdsOrNull())) {
                return new Result(false, "无权限访问该机构数据");
            }
            try {
                if (reportId != null) {
                    reportService.logHealthReportAccess(reportId,
                            null,
                            currentUsername(),
                            "MANAGER",
                            "VIEW_DETAIL",
                            "BACKEND",
                            "ip=" + (request == null ? "" : request.getRemoteAddr())
                                    + "; ua=" + (request == null ? "" : String.valueOf(request.getHeader("User-Agent"))));
                }
            } catch (Exception ignored) {
            }
            return new Result(true, "查询成功", report);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/health/pdf")
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    public void healthReportPdf(Integer reportId, Integer download, HttpServletRequest request, HttpServletResponse response) {
        if (response == null) {
            return;
        }
        if (reportId == null) {
            response.setStatus(400);
            return;
        }
        try {
            HealthReport report = reportService.getHealthReportDetail(reportId, null, false);
            if (report == null) {
                response.setStatus(404);
                return;
            }
            if (!isOrderAccessible(report.getOrderId(), institutionScopeHelper.getAllowedInstitutionIdsOrNull())) {
                response.setStatus(403);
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

            String operator = currentUsername();
            String wmReportNo = report.getReportNo() == null ? String.valueOf(reportId) : report.getReportNo();
            String defaultTpl = "仅供演示｜${reportNo}｜${operator}｜${now}";
            String tpl = defaultTpl;
            try {
                boolean isDownloadWm = download != null && download == 1;
                String baseTpl = systemSettingService == null
                        ? defaultTpl
                        : systemSettingService.getValue("WATERMARK_BACKEND_PDF_TEMPLATE", defaultTpl);
                String key = isDownloadWm ? "WATERMARK_BACKEND_PDF_DOWNLOAD_TEMPLATE" : "WATERMARK_BACKEND_PDF_INLINE_TEMPLATE";
                tpl = systemSettingService == null ? baseTpl : systemSettingService.getValue(key, baseTpl);
            } catch (Exception ignored) {
                tpl = defaultTpl;
            }
            String nowText = DateUtils.parseDate2String(new Date(), "yyyy-MM-dd HH:mm");
            params.put("watermarkText", renderWatermark(tpl, wmReportNo, operator, nowText));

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
                if (orderService != null && report.getOrderId() != null) {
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
                        null,
                        operator,
                        "MANAGER",
                        isDownload ? "PDF_DOWNLOAD" : "PDF_INLINE",
                        "BACKEND",
                        "ip=" + (request == null ? "" : request.getRemoteAddr())
                                + "; ua=" + (request == null ? "" : String.valueOf(request.getHeader("User-Agent"))));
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

    private String renderWatermark(String tpl, String reportNo, String operator, String now) {
        String t = tpl == null ? "" : tpl;
        String out = t.replace("${reportNo}", reportNo == null ? "" : reportNo)
                .replace("${operator}", operator == null ? "" : operator)
                .replace("${now}", now == null ? "" : now)
                // compatibility placeholders
                .replace("${memberPhone}", operator == null ? "" : operator);
        return out.replaceAll("\\$\\{[^}]+}", "");
    }

    @RequestMapping("/health/versions")
    public Result healthReportVersions(Integer reportId) {
        try {
            if (!isReportAccessible(reportId, institutionScopeHelper.getAllowedInstitutionIdsOrNull())) {
                return new Result(false, "无权限访问该机构数据");
            }
            List<HealthReportVersion> versions = reportService.findHealthReportVersions(reportId);
            return new Result(true, "查询成功", versions);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/health/metrics")
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    public Result healthReportMetrics(String startDate, String endDate) {
        try {
            Map<String, Object> metrics = reportService.getHealthReportMetrics(startDate, endDate, institutionScopeHelper.getAllowedInstitutionIdsOrNull());
            return new Result(true, "查询成功", metrics);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/health/managerWorkload")
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    public Result healthManagerWorkload(String startDate, String endDate) {
        try {
            List<Map<String, Object>> data = reportService.getHealthManagerWorkload(startDate, endDate, institutionScopeHelper.getAllowedInstitutionIdsOrNull());
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/health/audit/list")
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    public Result healthReportAuditList(String auditStatus,
                                        String reportStatus,
                                        String startDate,
                                        String endDate,
                                        String keyword) {
        try {
            List<Map<String, Object>> data = reportService.listHealthReportsForAudit(auditStatus,
                    reportStatus,
                    startDate,
                    endDate,
                    keyword,
                    institutionScopeHelper.getAllowedInstitutionIdsOrNull());
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/health/audit/approve")
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    public Result healthReportAuditApprove(Integer reportId, String signature, String remark) {
        if (reportId == null) {
            return new Result(false, "reportId不能为空");
        }
        try {
            String auditor = currentUsername();
            reportService.approveHealthReportAudit(reportId,
                    auditor,
                    signature,
                    remark,
                    institutionScopeHelper.getAllowedInstitutionIdsOrNull());
            return new Result(true, "审核通过");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "审核失败: " + e.getMessage());
        }
    }

    @RequestMapping("/health/audit/reject")
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    public Result healthReportAuditReject(Integer reportId, String remark) {
        if (reportId == null) {
            return new Result(false, "reportId不能为空");
        }
        try {
            reportService.rejectHealthReportAudit(reportId,
                    currentUsername(),
                    remark,
                    institutionScopeHelper.getAllowedInstitutionIdsOrNull());
            return new Result(true, "已驳回");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "操作失败: " + e.getMessage());
        }
    }

    @RequestMapping("/health/accessLogs")
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    public Result healthReportAccessLogs(Integer reportId, String action) {
        if (reportId == null) {
            return new Result(false, "reportId不能为空");
        }
        try {
            if (!isReportAccessible(reportId, institutionScopeHelper.getAllowedInstitutionIdsOrNull())) {
                return new Result(false, "无权限访问该机构数据");
            }
            List<Map<String, Object>> data = reportService.listHealthReportAccessLogs(reportId, action);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    private boolean isReportAccessible(Integer reportId, List<Integer> allowedInstitutionIds) {
        if (allowedInstitutionIds == null) {
            return true;
        }
        if (reportId == null) {
            return false;
        }
        try {
            HealthReport report = reportService.getHealthReportDetail(reportId, null, false);
            return report != null && isOrderAccessible(report.getOrderId(), allowedInstitutionIds);
        } catch (Exception ignored) {
            return false;
        }
    }

    private boolean isOrderAccessible(Integer orderId, List<Integer> allowedInstitutionIds) {
        if (allowedInstitutionIds == null) {
            return true;
        }
        if (orderId == null) {
            return false;
        }
        if (allowedInstitutionIds.isEmpty()) {
            return false;
        }
        try {
            Map map = orderService.findOrderById(orderId);
            Integer institutionId = extractInstitutionId(map);
            return institutionId != null && allowedInstitutionIds.contains(institutionId);
        } catch (Exception ignored) {
            return false;
        }
    }

    private Integer extractInstitutionId(Map map) {
        if (map == null) {
            return null;
        }
        Object v = map.get("address_id");
        if (v == null) {
            v = map.get("addressId");
        }
        return toInt(v);
    }

    private Integer toInt(Object v) {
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

    //导出运营数据
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    @RequestMapping("/exportBusinessReport")
    public Result exportBusinessReport(HttpServletRequest request, HttpServletResponse response) {
        try {
            Map<String, Object> result = reportService.getBusinessReportData(institutionScopeHelper.getAllowedInstitutionIdsOrNull());
            //取出返回结果数据，准备将报表数据写入到Excel文件中
            String reportDate = (String) result.get("reportDate");
            Integer todayNewMember = (Integer) result.get("todayNewMember");
            Integer totalMember = (Integer) result.get("totalMember");
            Integer thisWeekNewMember = (Integer) result.get("thisWeekNewMember");
            Integer thisMonthNewMember = (Integer) result.get("thisMonthNewMember");
            Integer todayOrderNumber = (Integer) result.get("todayOrderNumber");
            Integer thisWeekOrderNumber = (Integer) result.get("thisWeekOrderNumber");
            Integer thisMonthOrderNumber = (Integer) result.get("thisMonthOrderNumber");
            Integer todayVisitsNumber = (Integer) result.get("todayVisitsNumber");
            Integer thisWeekVisitsNumber = (Integer) result.get("thisWeekVisitsNumber");
            Integer thisMonthVisitsNumber = (Integer) result.get("thisMonthVisitsNumber");
            List<Map> hotSetmeal = (List<Map>) result.get("hotSetmeal");
            ClassPathResource template = new ClassPathResource("static/template/report_template.xlsx");
            XSSFWorkbook excel = new XSSFWorkbook(template.getInputStream());
            //读取第一个工作表
            XSSFSheet sheet = excel.getSheetAt(0);

            XSSFRow row = sheet.getRow(2);
            row.getCell(5).setCellValue(reportDate);//日期

            row = sheet.getRow(4);
            row.getCell(5).setCellValue(todayNewMember);//新增会员数（本日）
            row.getCell(7).setCellValue(totalMember);//总会员数

            row = sheet.getRow(5);
            row.getCell(5).setCellValue(thisWeekNewMember);//本周新增会员数
            row.getCell(7).setCellValue(thisMonthNewMember);//本月新增会员数

            row = sheet.getRow(7);
            row.getCell(5).setCellValue(todayOrderNumber);//今日预约数
            row.getCell(7).setCellValue(todayVisitsNumber);//今日到诊数

            row = sheet.getRow(8);
            row.getCell(5).setCellValue(thisWeekOrderNumber);//本周预约数
            row.getCell(7).setCellValue(thisWeekVisitsNumber);//本周到诊数

            row = sheet.getRow(9);
            row.getCell(5).setCellValue(thisMonthOrderNumber);//本月预约数
            row.getCell(7).setCellValue(thisMonthVisitsNumber);//本月到诊数
            int rowNum = 12;
            for (Map map : hotSetmeal) {//热门套餐
                String name = (String) map.get("name");
                Long setmeal_count = (Long) map.get("setmeal_count");
                BigDecimal proportion = (BigDecimal) map.get("proportion");
                row = sheet.getRow(rowNum++);
                row.getCell(4).setCellValue(name);//套餐名称
                row.getCell(5).setCellValue(setmeal_count);//预约数量
                row.getCell(6).setCellValue(proportion.doubleValue());//占比
            }
            //使用输出流进行表格下载,基于浏览器作为客户端下载
            OutputStream out = response.getOutputStream();
            response.setContentType("application/vnd.ms-excel");//代表的是Excel文件类型
            response.setHeader("content-Disposition", "attachment;filename=report.xlsx");//指定以附件形式进行下载
            excel.write(out);
            out.flush();
            out.close();
            excel.close();
            return new Result(true, MessageConstant.GET_BUSINESS_REPORT_SUCCESS);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.GET_BUSINESS_REPORT_FAIL);
        }
    }

    //导出PDF
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    @RequestMapping("/exportBusinessReport4PDF")
    public Result exportBusinessReport4PDF(HttpServletRequest request, HttpServletResponse response) {
        try {
            Map<String, Object> result = reportService.getBusinessReportData(institutionScopeHelper.getAllowedInstitutionIdsOrNull());
            List<Map> hotSetmeal = (List<Map>) result.get("hotSetmeal");
            ClassPathResource template = new ClassPathResource("static/template/health_business3.jrxml");
            JasperReport jasperReport = JasperCompileManager.compileReport(template.getInputStream());
            JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, result, new JRBeanCollectionDataSource(hotSetmeal));
            //创建输出流，用于从服务器写数据到客户端浏览器
            ServletOutputStream out = response.getOutputStream();
            response.setContentType("application/pdf");
            response.setHeader("content-Disposition", "attachment;filename=report.pdf");
            //输出文件
            JasperExportManager.exportReportToPdfStream(jasperPrint,out);
            out.flush();
            out.close();
            return new Result(true, MessageConstant.GET_BUSINESS_REPORT_SUCCESS);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.GET_BUSINESS_REPORT_FAIL);
        }
    }
}



