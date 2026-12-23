package com.healthboot.controller;

import org.apache.dubbo.config.annotation.Reference;
import com.healthboot.constant.MessageConstant;
import com.healthboot.entity.Result;
import com.healthboot.pojo.Member;
import com.healthboot.pojo.Setmeal;
import com.healthboot.service.SetmealService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.List;

@RestController
@RequestMapping("/setmeal")
public class SetMealController {
    @Reference
    private SetmealService setMealService;

    @RequestMapping("/getSetmeal")
    public Result getSetmeal(String keyword) {
        try {
            List<Setmeal> setMealList = (keyword == null || keyword.trim().isEmpty())
                    ? setMealService.findAll()
                    : setMealService.findAllByKeyword(keyword);
            return new Result(true, MessageConstant.GET_SETMEAL_LIST_SUCCESS, setMealList);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.GET_SETMEAL_LIST_FAIL);
        }
    }

    /**
     * 返回套餐详情和手机号用于回显
     *
     * @param id      套餐id
     * @param request 用于获取存储在session中的member对象
     * @return
     */
    @RequestMapping("/findById")
    public Result findById(Integer id, HttpServletRequest request) {
        try {
            //获取套餐对象
            Setmeal setmeal = setMealService.findById(id);

            //获取存储在session中的member对象
            Member member = (Member) request.getSession().getAttribute("MemberMessage");

            if (member == null) {
                return new Result(false, "授权过期，请重新登录！");
            }

            //获取登录用户的电话号码
            String email = member.getEmail();
            if (email == null || email.trim().isEmpty()) {
                email = member.getPhoneNumber();
            }

            //把套餐对象和电话号码封装进map集合中
            HashMap dataMap = new HashMap();
            if (member.getName() != null && member.getName().length() > 0) {
                dataMap.put("memberName", member.getName());
            }
            dataMap.put("setmeal", setmeal);
            dataMap.put("email", email);
            dataMap.put("idCard", member.getIdCard());

            return new Result(true, MessageConstant.QUERY_SETMEAL_SUCCESS, dataMap);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.QUERY_SETMEAL_FAIL);
        }
    }
}
