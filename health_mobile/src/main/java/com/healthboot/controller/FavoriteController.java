package com.healthboot.controller;

import com.healthboot.entity.Result;
import com.healthboot.pojo.Member;
import com.healthboot.service.FavoriteService;
import org.apache.dubbo.config.annotation.Reference;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/favorite")
public class FavoriteController {

    @Reference
    private FavoriteService favoriteService;

    @RequestMapping("/toggle")
    public Result toggle(Integer setmealId, HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        if (setmealId == null) {
            return new Result(false, "套餐ID不能为空");
        }
        try {
            boolean favorite = favoriteService.toggle(member.getId(), setmealId);
            Map<String, Object> data = new HashMap<>();
            data.put("favorite", favorite);
            return new Result(true, favorite ? "收藏成功" : "已取消收藏", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "收藏操作失败");
        }
    }

    @RequestMapping("/check")
    public Result check(Integer setmealId, HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        if (setmealId == null) {
            return new Result(false, "套餐ID不能为空");
        }
        try {
            boolean favorite = favoriteService.isFavorite(member.getId(), setmealId);
            Map<String, Object> data = new HashMap<>();
            data.put("favorite", favorite);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/myList")
    public Result myList(HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        try {
            List<Map<String, Object>> data = favoriteService.listByMember(member.getId());
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/recommend")
    public Result recommend(Integer limit, HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        try {
            List<Map<String, Object>> data = favoriteService.recommendByMember(member.getId(), limit);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    private Member getCurrentMember(HttpServletRequest request) {
        return (Member) request.getSession().getAttribute("MemberMessage");
    }
}
