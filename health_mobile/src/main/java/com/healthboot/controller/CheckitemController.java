package com.healthboot.controller;

import org.apache.dubbo.config.annotation.Reference;
import com.healthboot.constant.MessageConstant;
import com.healthboot.entity.Result;
import com.healthboot.pojo.CheckGroup;
import com.healthboot.pojo.CheckItem;
import com.healthboot.pojo.Member;
import com.healthboot.pojo.User;
import com.healthboot.service.CheckGroupService;
import com.healthboot.service.CheckItemService;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/checkitem")
public class CheckitemController {
    @Reference
    private CheckItemService checkItemService;

    @Reference
    private CheckGroupService checkGroupService;

    //不带分页的查询所有
    @RequestMapping("/findAll")
    public Result findAll(){
        List<CheckItem> data=null;
        try {
            data= checkItemService.findAll();
        }catch (Exception e){
            e.printStackTrace();
            return new Result(false, MessageConstant.QUERY_CHECKITEM_FAIL);
        }
        return new Result(true,MessageConstant.QUERY_CHECKITEM_SUCCESS,data);
    }


    @RequestMapping("/submitCheckitem")
    public Result submitCheckitem(@RequestBody Member member, Integer[] checkitemIds){
        /*System.out.println(member.getId());
        for (Integer i : checkitemIds) {
            System.out.println(i);
        }*/
        checkGroupService.submitCheckitem(member,checkitemIds);
        return new Result(true,MessageConstant.SUMBIT_CHICKITEM_SUCCESS);
/*        try {
        }catch (Exception e){
            e.printStackTrace();
            return new Result(false, MessageConstant.EDIT_CHECKGROUP_FAIL);
        }*/
    }
    @RequestMapping("/findItem")
    public Result findItem(@RequestBody Member member){
        List<CheckItem> data=null;
        try {
            data= checkItemService.findItem(member);
        }catch (Exception e){
            e.printStackTrace();
            return new Result(false, MessageConstant.QUERY_CHECKITEM_FAIL);
        }
        return new Result(true,MessageConstant.QUERY_CHECKITEM_SUCCESS,data);
    }
}
