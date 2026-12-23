package com.healthboot.controller;

import com.healthboot.entity.Result;
import com.healthboot.service.FavoriteService;
import org.apache.dubbo.config.annotation.Reference;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/favorite")
public class FavoriteController {

    @Reference
    private FavoriteService favoriteService;

    @RequestMapping("/stat/topSetmeal")
    public Result statTopSetmeal(Integer limit) {
        try {
            List<Map<String, Object>> data = favoriteService.statTopSetmeal(limit);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/member/list")
    public Result memberList(Integer memberId) {
        if (memberId == null) {
            return new Result(false, "会员ID不能为空");
        }
        try {
            List<Map<String, Object>> data = favoriteService.listByMember(memberId);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/member/recommend")
    public Result memberRecommend(Integer memberId, Integer limit) {
        if (memberId == null) {
            return new Result(false, "会员ID不能为空");
        }
        try {
            List<Map<String, Object>> data = favoriteService.recommendByMember(memberId, limit);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }
}
