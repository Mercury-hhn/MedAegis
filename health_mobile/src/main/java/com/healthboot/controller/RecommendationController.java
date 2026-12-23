package com.healthboot.controller;

import com.healthboot.dto.RecommendationPlan;
import com.healthboot.entity.Result;
import com.healthboot.pojo.Member;
import com.healthboot.service.RecommendationService;
import org.apache.dubbo.config.annotation.Reference;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/recommendation")
public class RecommendationController {

    @Reference
    private RecommendationService recommendationService;

    @RequestMapping("/memberPlan")
    public Result memberPlan(HttpServletRequest request) {
        Member member = (Member) request.getSession().getAttribute("MemberMessage");
        if (member == null || member.getId() == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        try {
            RecommendationPlan plan = recommendationService.generatePlan(member.getId());
            return new Result(true, "查询成功", plan);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }
}
