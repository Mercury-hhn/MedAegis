package com.healthboot.controller;

import org.apache.dubbo.config.annotation.Reference;
import com.healthboot.constant.MessageConstant;
import com.healthboot.entity.Result;
import com.healthboot.pojo.Member;
import com.healthboot.pojo.Address;
import com.healthboot.service.AddressService;
import com.healthboot.service.OrderService;
import com.healthboot.service.SetmealService;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/order")
public class OrderController {
    @Reference
    private OrderService orderService;
    @Reference
    private AddressService addressService;
    @Reference
    private SetmealService setMealService;

    /**
     * 签发预约提交一次性幂等令牌（防前端重复点击与重试双单）
     */
    @RequestMapping("/idempotencyToken")
    public Result idempotencyToken(HttpServletRequest request) {
        Member member = (Member) request.getSession().getAttribute("MemberMessage");
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        try {
            String token = orderService.issueIdempotencyToken(member.getId());
            return new Result(true, "获取幂等令牌成功", token);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "获取幂等令牌失败");
        }
    }

    @RequestMapping("/submit")
    public Result submit(@RequestBody Map dataMap, HttpServletRequest request) {
        try {
            if (dataMap != null && request != null) {
                Member member = (Member) request.getSession().getAttribute("MemberMessage");
                if (member != null && member.getId() != null) {
                    dataMap.put("_loginMemberId", member.getId());
                }
            }
            return orderService.submit(dataMap);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "预约失败");
        }
    }

    @RequestMapping("/findById")
    public Result findById(Integer id) {
        try {
            Map dataMap = orderService.findById(id);
            return new Result(true, MessageConstant.QUERY_ORDER_SUCCESS, dataMap);
        } catch (Exception e) {
            return new Result(false, MessageConstant.QUERY_ORDER_FAIL);
        }
    }

    @RequestMapping("/findAll")
    public Result findAll() {
        try {
            List<Address> address = addressService.findAll();
            return new Result(true, MessageConstant.GET_ADDRESS_SUCCESS, address);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.GET_ADDRESS_FAIL);
        }
    }

    @RequestMapping("/findAll4OrderAndSetmeal")
    public Result findAll4OrderAndSetmeal(HttpServletRequest request) {
        try {
            Member member = (Member) request.getSession().getAttribute("MemberMessage");
            Integer memberId = member.getId();
            List<Map> dataMap = orderService.findAll4OrderAndSetmeal(memberId);
            return new Result(true, "查询成功", dataMap);
        } catch (Exception e) {
            return new Result(false, "服务器异常");
        }
    }

    @RequestMapping("/findCheckedOrderAndSetMeal")
    public Result findCheckedOrderAndSetMeal(HttpServletRequest request) {
        try {
            Member member = (Member) request.getSession().getAttribute("MemberMessage");
            Integer memberId = member.getId();
            List<Map> dataMap = orderService.findCheckedOrderAndSetMeal(memberId);
            return new Result(true, "查询成功", dataMap);
        } catch (Exception e) {
            return new Result(false, "服务器异常");
        }
    }

    @RequestMapping("/findSetmealByIdAndDate")
    public Result findSetmealByIdAndDate(@RequestBody Map map, HttpServletRequest request) {
        try {
            String startDate = (String) map.get("startDate");
            if (startDate == null || startDate.length() == 0) {
                startDate = "1970-01-01";
            }
            String endDate = (String) map.get("endDate");
            if (endDate == null || endDate.length() == 0) {
                endDate = new SimpleDateFormat("yyyy-MM-dd").format(new Date());
            }
            Member member = (Member) request.getSession().getAttribute("MemberMessage");
            Integer memberId = member.getId();
            String setmealName = (String) map.get("setmealName");
            List<Map> dataMap = orderService.findSetmealByIdAndDate(memberId, startDate, endDate, setmealName);
            return new Result(true, "查询成功", dataMap);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/findAllDataByOrderId")
    public Result findAllDataByOrderId(Integer orderId) {
        try {
            Map dataMap = orderService.findAllDataByOrderId(orderId);
            return new Result(true, "查询成功", dataMap);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/slotOptions")
    public Result slotOptions(String orderDate, Integer addressId) {
        if (orderDate == null || orderDate.trim().isEmpty()) {
            return new Result(false, "orderDate不能为空");
        }
        try {
            List<Map<String, Object>> data = orderService.listSlotOptions(orderDate, addressId);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/cancel")
    public Result cancel(@RequestBody Map<String, Object> payload, HttpServletRequest request) {
        Member member = (Member) request.getSession().getAttribute("MemberMessage");
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        if (payload == null || payload.get("orderId") == null) {
            return new Result(false, "orderId不能为空");
        }
        try {
            Integer orderId = Integer.valueOf(String.valueOf(payload.get("orderId")));
            String reason = payload.get("reason") == null ? null : String.valueOf(payload.get("reason"));
            return orderService.cancel(member.getId(), orderId, reason);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "取消失败");
        }
    }

    @RequestMapping("/reschedule")
    public Result reschedule(@RequestBody Map<String, Object> payload, HttpServletRequest request) {
        Member member = (Member) request.getSession().getAttribute("MemberMessage");
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        if (payload == null || payload.get("orderId") == null) {
            return new Result(false, "orderId不能为空");
        }
        if (payload.get("newOrderDate") == null) {
            return new Result(false, "newOrderDate不能为空");
        }
        try {
            Integer orderId = Integer.valueOf(String.valueOf(payload.get("orderId")));
            String newOrderDate = String.valueOf(payload.get("newOrderDate"));
            String appointmentSlot = payload.get("appointmentSlot") == null ? null : String.valueOf(payload.get("appointmentSlot"));
            String reason = payload.get("reason") == null ? null : String.valueOf(payload.get("reason"));
            return orderService.reschedule(member.getId(), orderId, newOrderDate, appointmentSlot, reason);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "改期失败");
        }
    }

    @RequestMapping("/detail")
    public Result detail(Integer orderId, HttpServletRequest request) {
        Member member = (Member) request.getSession().getAttribute("MemberMessage");
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        if (orderId == null) {
            return new Result(false, "orderId不能为空");
        }
        try {
            Map data = orderService.findDetailForMember(member.getId(), orderId);
            if (data == null) {
                return new Result(false, "订单不存在或无权访问");
            }
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }
}
