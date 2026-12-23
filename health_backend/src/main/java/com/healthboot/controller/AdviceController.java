package com.healthboot.controller;

import org.apache.dubbo.config.annotation.Reference;
import com.healthboot.entity.Result;
import com.healthboot.pojo.Order;
import com.healthboot.service.AdviceService;
import com.healthboot.service.OrderService;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 干预建议 后台管理
 * 目的：实现干预对会员 进行添加 饮食 、运动信息、健康信息、健康师 到预约表中
 */
@RestController
@RequestMapping("/advice")
public class AdviceController {
    @Reference
    private AdviceService adviceService;
    @Reference
    private OrderService orderService;

    /**
     * 保存健康建议信息
     *
     * @param suggestion 建议页面中输入的建议信息
     * @param foodIds    建议页面中的饮食id数组
     * @param sportIds   运动id数组
     * @param orderId    预约表的id值
     * @return 返回添加成功或失败的消息
     */
    @RequestMapping("/add") //[a1,a2]  [b1,b2]
    public Result add(String suggestion, String[] foodIds, String[] sportIds, Integer orderId) {
        try {
            User user = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            //获取登录的用户名 进一步获取到用户的角色信息(管理师)
            if (user != null) {
                String username = user.getUsername();
                adviceService.add(orderId, foodIds, sportIds, username, suggestion);//添加数据
            }
            return new Result(true, "添加建议成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "添加建议失败");
        }
    }

    /**
     * 实现对健康干预信息的数据回显
     *
     * @param id 预约订单的id值
     * @return 返回一个包含：建议 运动 饮食 健康管理的分装类
     */
    @RequestMapping("/findHealthMessageById")
    public Result findHealtMessageById(Integer id) {
        try {
            Order order = orderService.findHealtMessageById(id);
            if (order == null) {
                return new Result(true, "查询预约表成功", new Order());
            }
            return new Result(true, "查询预约表成功", order);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "更新建议失败");
        }
    }

    /**
     * 建议审核列表（A5）
     */
    @RequestMapping("/audit/list")
    public Result auditList(String status, String startDate, String endDate, String keyword) {
        try {
            List<Map<String, Object>> data = adviceService.listForAudit(status, startDate, endDate, keyword);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    /**
     * 审核通过
     */
    @RequestMapping("/audit/approve")
    public Result auditApprove(Integer orderId, String remark) {
        if (orderId == null) {
            return new Result(false, "orderId不能为空");
        }
        try {
            adviceService.approveSuggestion(orderId, currentUsername(), remark);
            return new Result(true, "审核通过");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "操作失败: " + e.getMessage());
        }
    }

    /**
     * 审核驳回
     */
    @RequestMapping("/audit/reject")
    public Result auditReject(Integer orderId, String remark) {
        if (orderId == null) {
            return new Result(false, "orderId不能为空");
        }
        try {
            adviceService.rejectSuggestion(orderId, currentUsername(), remark);
            return new Result(true, "已驳回");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "操作失败: " + e.getMessage());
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
