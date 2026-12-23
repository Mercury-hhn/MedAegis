package com.healthboot.controller;

import com.healthboot.entity.Result;
import com.healthboot.pojo.HealthReport;
import com.healthboot.pojo.HealthReportItem;
import com.healthboot.pojo.Order;
import com.healthboot.security.InstitutionScopeHelper;
import com.healthboot.service.AiAssistantService;
import com.healthboot.service.FollowupTaskService;
import com.healthboot.service.OrderService;
import com.healthboot.service.ReportService;
import org.apache.dubbo.config.annotation.Reference;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/followup_task")
public class FollowupTaskController {

    @Reference
    private FollowupTaskService followupTaskService;

    @Reference
    private OrderService orderService;

    @Reference
    private ReportService reportService;

    @Reference
    private AiAssistantService aiAssistantService;

    @Autowired
    private InstitutionScopeHelper institutionScopeHelper;

    @RequestMapping("/myList")
    public Result myList(String status, String dueStart, String dueEnd, String keyword) {
        try {
            String managerName = currentUsername();
            List<Map<String, Object>> data = followupTaskService.listManagerTasks(managerName, status, dueStart, dueEnd, keyword);
            List<Integer> allowedInstitutionIds = institutionScopeHelper.getAllowedInstitutionIdsOrNull();
            if (allowedInstitutionIds != null) {
                List<Map<String, Object>> filtered = new ArrayList<>();
                Map<Integer, Boolean> memberOkCache = new HashMap<>();
                Map<Integer, Boolean> reportOkCache = new HashMap<>();
                for (Map<String, Object> row : data) {
                    if (row == null) {
                        continue;
                    }
                    Integer reportId = toInteger(row.get("reportId"));
                    Integer memberId = toInteger(row.get("memberId"));
                    boolean ok;
                    if (reportId != null) {
                        Boolean cached = reportOkCache.get(reportId);
                        ok = cached != null ? cached : isReportAccessible(reportId, memberId, allowedInstitutionIds);
                        reportOkCache.put(reportId, ok);
                    } else {
                        Boolean cached = memberOkCache.get(memberId);
                        ok = cached != null ? cached : isMemberAccessible(memberId, allowedInstitutionIds);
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

    @RequestMapping("/detail")
    public Result detail(Integer taskId) {
        if (taskId == null) {
            return new Result(false, "taskId不能为空");
        }
        try {
            Map<String, Object> data = followupTaskService.getTaskDetail(taskId, currentUsername());
            if (!isTaskAccessible(data)) {
                return new Result(false, "无权限访问该机构数据");
            }
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/records")
    public Result records(Integer taskId) {
        if (taskId == null) {
            return new Result(false, "taskId不能为空");
        }
        try {
            Map<String, Object> task = followupTaskService.getTaskDetail(taskId, currentUsername());
            if (!isTaskAccessible(task)) {
                return new Result(false, "无权限访问该机构数据");
            }
            List<Map<String, Object>> data = followupTaskService.listTaskRecords(taskId, currentUsername());
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/complete")
    public Result complete(Integer taskId, Integer resultScore, String resultLevel, String note, String aiScript) {
        if (taskId == null) {
            return new Result(false, "taskId不能为空");
        }
        try {
            Map<String, Object> task = followupTaskService.getTaskDetail(taskId, currentUsername());
            if (!isTaskAccessible(task)) {
                return new Result(false, "无权限访问该机构数据");
            }
            followupTaskService.completeTask(taskId, currentUsername(), resultScore, resultLevel, note, aiScript);
            return new Result(true, "已完成");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "操作失败: " + e.getMessage());
        }
    }

    @RequestMapping("/create")
    public Result create(Integer memberId, Integer reportId, String riskLevel, String dueDate, String goal) {
        if (memberId == null) {
            return new Result(false, "memberId不能为空");
        }
        try {
            List<Integer> allowedInstitutionIds = institutionScopeHelper.getAllowedInstitutionIdsOrNull();
            if (allowedInstitutionIds != null) {
                if (reportId != null) {
                    if (!isReportAccessible(reportId, memberId, allowedInstitutionIds)) {
                        return new Result(false, "无权限访问该机构数据");
                    }
                } else {
                    if (!isMemberAccessible(memberId, allowedInstitutionIds)) {
                        return new Result(false, "无权限访问该机构数据");
                    }
                }
            }
            followupTaskService.createTask(memberId, reportId, currentUsername(), riskLevel, dueDate, goal);
            return new Result(true, "创建成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "创建失败: " + e.getMessage());
        }
    }

    @RequestMapping("/aiScript")
    public Result aiScript(Integer taskId) {
        if (taskId == null) {
            return new Result(false, "taskId不能为空");
        }
        try {
            Map<String, Object> task = followupTaskService.getTaskDetail(taskId, currentUsername());
            if (task == null || task.isEmpty()) {
                return new Result(false, "任务不存在");
            }
            if (!isTaskAccessible(task)) {
                return new Result(false, "无权限访问该机构数据");
            }
            String memberName = String.valueOf(task.getOrDefault("memberName", ""));
            String goal = String.valueOf(task.getOrDefault("goal", ""));
            Integer reportId = task.get("reportId") == null ? null : Integer.valueOf(String.valueOf(task.get("reportId")));

            String reportSummary = buildReportSummary(reportId);
            String script = aiAssistantService.generateFollowupScript(memberName, goal, reportSummary);
            return new Result(true, "生成成功", script);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "生成失败: " + e.getMessage());
        }
    }

    private String buildReportSummary(Integer reportId) {
        if (reportId == null) {
            return "暂无关联报告（可根据会员档案进行随访沟通）。";
        }
        try {
            HealthReport report = reportService.getHealthReportDetail(reportId, null, false);
            if (report == null) {
                return "报告不存在或已被删除。";
            }
            List<HealthReportItem> items = reportService.findHealthReportItems(reportId, null);
            if (items == null) {
                items = Collections.emptyList();
            }

            StringBuilder sb = new StringBuilder();
            sb.append("报告编号：").append(report.getReportNo()).append("；");
            sb.append("日期：").append(report.getReportDate()).append("；");
            sb.append("机构：").append(report.getInstitutionName()).append("；");
            sb.append("风险等级：").append(report.getRiskLevel()).append("；");
            sb.append("异常指标：").append(report.getAbnormalCount()).append("/").append(report.getIndicatorCount()).append("；");
            sb.append("异常摘要：").append(report.getAbnormalSummary()).append("；");
            sb.append("关键指标：").append(report.getKeyIndicators()).append("。");

            if (!items.isEmpty()) {
                sb.append(" 指标明细：");
                int n = Math.min(8, items.size());
                for (int i = 0; i < n; i++) {
                    HealthReportItem it = items.get(i);
                    if (it == null) continue;
                    sb.append(it.getIndicatorName() == null ? it.getIndicatorCode() : it.getIndicatorName());
                    if (it.getValueNum() != null) {
                        sb.append("=").append(it.getValueNum());
                    } else if (StringUtils.hasText(it.getValueText())) {
                        sb.append("=").append(it.getValueText());
                    }
                    if (StringUtils.hasText(it.getUnit())) {
                        sb.append(it.getUnit());
                    }
                    if (it.getRefMin() != null && it.getRefMax() != null) {
                        sb.append("(参考").append(it.getRefMin()).append("~").append(it.getRefMax()).append(")");
                    }
                    if (it.getIsAbnormal() != null && it.getIsAbnormal() == 1) {
                        sb.append("[异常]");
                    }
                    if (i < n - 1) sb.append("；");
                }
            }
            return sb.toString();
        } catch (Exception e) {
            return "报告摘要构建失败：" + e.getMessage();
        }
    }

    private boolean isTaskAccessible(Map<String, Object> task) {
        List<Integer> allowedInstitutionIds = institutionScopeHelper.getAllowedInstitutionIdsOrNull();
        if (allowedInstitutionIds == null) {
            return true;
        }
        if (task == null || task.isEmpty()) {
            return false;
        }
        Integer memberId = toInteger(task.get("memberId"));
        Integer reportId = toInteger(task.get("reportId"));
        if (reportId != null) {
            return isReportAccessible(reportId, memberId, allowedInstitutionIds);
        }
        return isMemberAccessible(memberId, allowedInstitutionIds);
    }

    private boolean isReportAccessible(Integer reportId, Integer memberId, List<Integer> allowedInstitutionIds) {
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
            if (report == null) {
                return false;
            }
            Integer orderId = report.getOrderId();
            if (orderId == null) {
                return isMemberAccessible(report.getMemberId() == null ? memberId : report.getMemberId(), allowedInstitutionIds);
            }
            Map map = orderService.findOrderById(orderId);
            Integer institutionId = extractInstitutionId(map);
            return institutionId != null && allowedInstitutionIds.contains(institutionId);
        } catch (Exception ignored) {
            return false;
        }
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

    private Integer extractInstitutionId(Map map) {
        if (map == null) {
            return null;
        }
        Object v = map.get("address_id");
        if (v == null) {
            v = map.get("addressId");
        }
        return toInteger(v);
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
