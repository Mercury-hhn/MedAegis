package com.healthboot.controller;

import org.apache.dubbo.config.annotation.Reference;
import com.healthboot.entity.Conditions;
import com.healthboot.entity.PageResult;
import com.healthboot.entity.Result;
import com.healthboot.pojo.Order;
import com.healthboot.security.InstitutionScopeHelper;
import com.healthboot.service.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/order")
public class OrderController {
    @Reference
    private OrderService orderService;

    @Autowired
    private InstitutionScopeHelper institutionScopeHelper;


    //分页查询
    @RequestMapping("/findByPageAndCondition")
    public Result findByPageAndCondition(@RequestBody Conditions conditions) {
        if (conditions != null) {
            conditions.setInstitutionIds(institutionScopeHelper.getAllowedInstitutionIdsOrNull());
        }
        PageResult result = orderService.findByPageAndCondition(conditions);
        return new Result(true, "查询成功", result);
    }

    /**
     * 分页查询（过滤未就诊）
     * @param conditions
     * @return
     */
    @RequestMapping("/findLookedPage")
    public Result findLookedPage(@RequestBody Conditions conditions) {
        if (conditions != null) {
            conditions.setInstitutionIds(institutionScopeHelper.getAllowedInstitutionIdsOrNull());
        }
        PageResult result = orderService.findLookedPage(conditions);
        return new Result(true, "查询成功", result);
    }

    //编辑操作，先查询点击对象的id
    @RequestMapping("/findOrderById")
    public Result findOrderById(Integer id) {
        try {
            Map map = orderService.findOrderById(id);
            if (!institutionScopeHelper.isAllowedInstitutionId(extractInstitutionId(map))) {
                return new Result(false, "无权限访问该机构数据");
            }
            return new Result(true, "查询成功", map);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    //通过订单id查询套餐id
    @RequestMapping("/findSetmealIdsByOrderId")
    public Result findSetmealIdsByOrderId(Integer id) {
        try {
            Map map = orderService.findOrderById(id);
            if (!institutionScopeHelper.isAllowedInstitutionId(extractInstitutionId(map))) {
                return new Result(false, "无权限访问该机构数据");
            }
            List<Integer> setmealIds = orderService.findSetmealIdsByOrderId(id);
            return new Result(true, "查询成功", setmealIds);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    //保存编辑后的数据
    @RequestMapping("/edit")
    public Result edit(Integer setmealId, @RequestBody Map map) {
        try {
            Integer orderId = map == null ? null : toInteger(map.get("id"));
            if (orderId != null) {
                Map old = orderService.findOrderById(orderId);
                if (!institutionScopeHelper.isAllowedInstitutionId(extractInstitutionId(old))) {
                    return new Result(false, "无权限访问该机构数据");
                }
            }
            orderService.edit(setmealId, map);
            return new Result(true, "编辑成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "编辑失败");
        }
    }


    //删除预约
    @RequestMapping("/delete")
    public Result delete(Integer id) {
        try {
            Map old = orderService.findOrderById(id);
            if (!institutionScopeHelper.isAllowedInstitutionId(extractInstitutionId(old))) {
                return new Result(false, "无权限访问该机构数据");
            }
            orderService.delete(id);
            return new Result(true, "删除成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "删除失败");
        }
    }

    //新增预约
    @RequestMapping("/addPhoneOrder")
    public Result addPhoneOrder(@RequestBody Map map) throws Exception {
        map.put("orderType", Order.ORDERTYPE_TELEPHONE);
        return orderService.addPhoneOrder(map);
    }

    //修改预约状态
    @RequestMapping("/statusEdit")
    public Result statusEdit(Integer id) {
        try {
            Map old = orderService.findOrderById(id);
            if (!institutionScopeHelper.isAllowedInstitutionId(extractInstitutionId(old))) {
                return new Result(false, "无权限访问该机构数据");
            }
            orderService.statusEdit(id);
            return new Result(true, "修改成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "修改失败");
        }
    }

    /**
     * 取消原因统计（用于运营数据/报表补齐）
     */
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    @RequestMapping("/cancelReasonStats")
    public Result cancelReasonStats(String startDate, String endDate, Integer limit) {
        try {
            List<Integer> institutionIds = institutionScopeHelper.getAllowedInstitutionIdsOrNull();
            List<Map<String, Object>> data = orderService.cancelReasonStats(startDate, endDate, limit, institutionIds);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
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
}
