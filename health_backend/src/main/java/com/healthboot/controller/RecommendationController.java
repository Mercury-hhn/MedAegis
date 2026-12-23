package com.healthboot.controller;

import org.apache.dubbo.config.annotation.Reference;
import com.healthboot.constant.MessageConstant;
import com.healthboot.dto.RecommendationPlan;
import com.healthboot.entity.Result;
import com.healthboot.service.RecommendationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/recommendation")
public class RecommendationController {

    @Reference
    private RecommendationService recommendationService;

    @GetMapping("/memberPlan")
    public Result getPlan(Integer memberId) {
        try {
            RecommendationPlan plan = recommendationService.generatePlan(memberId);
            return new Result(true, MessageConstant.GET_RECOMMENDATION_SUCCESS, plan);
        } catch (IllegalArgumentException ex) {
            return new Result(false, ex.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.GET_RECOMMENDATION_FAIL);
        }
    }
}
