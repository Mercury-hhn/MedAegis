package com.healthboot.controller;

import com.healthboot.entity.Result;
import com.healthboot.pojo.HealthReport;
import com.healthboot.security.InstitutionScopeHelper;
import com.healthboot.service.OrderService;
import com.healthboot.service.ReportService;
import com.healthboot.service.ReportInterpretationService;
import org.apache.dubbo.config.annotation.Reference;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * B5：体检报告解读与反馈（后台）
 */
@RestController
@RequestMapping("/report/interpretation")
public class ReportInterpretationController {

    @Reference
    private ReportInterpretationService reportInterpretationService;

    @Reference
    private ReportService reportService;

    @Reference
    private OrderService orderService;

    @Autowired
    private InstitutionScopeHelper institutionScopeHelper;

    @RequestMapping("/detail")
    public Result detail(Integer reportId) {
        if (reportId == null) {
            return new Result(false, "reportId不能为空");
        }
        if (!isReportAccessible(reportId)) {
            return new Result(false, "无权限访问该机构数据");
        }
        try {
            Map<String, Object> data = reportInterpretationService.detailForManager(reportId);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败: " + e.getMessage());
        }
    }

    @RequestMapping("/save")
    public Result save(Integer reportId, String content) {
        if (reportId == null) {
            return new Result(false, "reportId不能为空");
        }
        if (!isReportAccessible(reportId)) {
            return new Result(false, "无权限访问该机构数据");
        }
        try {
            reportInterpretationService.saveInterpretation(reportId, currentUsername(), content);
            return new Result(true, "保存成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "保存失败: " + e.getMessage());
        }
    }

    @RequestMapping("/reply")
    public Result reply(Integer reportId, String content) {
        if (reportId == null) {
            return new Result(false, "reportId不能为空");
        }
        if (!isReportAccessible(reportId)) {
            return new Result(false, "无权限访问该机构数据");
        }
        try {
            reportInterpretationService.addManagerReply(reportId, currentUsername(), content);
            return new Result(true, "回复成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "回复失败: " + e.getMessage());
        }
    }

    private boolean isReportAccessible(Integer reportId) {
        List<Integer> allowedInstitutionIds = institutionScopeHelper.getAllowedInstitutionIdsOrNull();
        if (allowedInstitutionIds == null) {
            return true;
        }
        if (reportId == null) {
            return false;
        }
        if (allowedInstitutionIds.isEmpty()) {
            return false;
        }
        try {
            HealthReport report = reportService.getHealthReportDetail(reportId, null, false);
            if (report == null || report.getOrderId() == null) {
                return false;
            }
            Map order = orderService.findOrderById(report.getOrderId());
            Integer institutionId = extractInstitutionId(order);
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
}
