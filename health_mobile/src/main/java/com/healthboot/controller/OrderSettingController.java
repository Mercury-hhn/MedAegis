package com.healthboot.controller;

import com.healthboot.constant.MessageConstant;
import com.healthboot.entity.Result;
import com.healthboot.pojo.Member;
import com.healthboot.service.OrderSettingService;
import org.apache.dubbo.config.annotation.Reference;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/ordersetting")
public class OrderSettingController {

    @Reference
    private OrderSettingService orderSettingService;

    @RequestMapping("/getOrderSettingByMonth")
    public Result getOrderSettingByMonth(String date, HttpServletRequest request) {
        Member member = (Member) request.getSession().getAttribute("MemberMessage");
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        if (date == null || date.trim().isEmpty()) {
            return new Result(false, "date不能为空");
        }
        try {
            List<Map> data = orderSettingService.getOrderSettingByMonth(date.trim());
            return new Result(true, MessageConstant.GET_ORDERSETTING_SUCCESS, data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.GET_ORDERSETTING_FAIL);
        }
    }
}
