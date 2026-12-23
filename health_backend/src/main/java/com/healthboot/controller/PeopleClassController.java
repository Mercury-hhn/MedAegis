package com.healthboot.controller;

import org.apache.dubbo.config.annotation.Reference;
import com.healthboot.constant.MessageConstant;
import com.healthboot.dto.PeopleClassView;
import com.healthboot.entity.PageResult;
import com.healthboot.entity.QueryPageBean;
import com.healthboot.entity.Result;
import com.healthboot.pojo.PeopleClass;
import com.healthboot.service.PeopleClassService;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/peopleclass")
public class PeopleClassController {
    @Reference
    private PeopleClassService peopleClassService;

    @RequestMapping("/findPage")
    public PageResult findPage(@RequestBody QueryPageBean queryPageBean) {
        return peopleClassService.findPage(queryPageBean);
    }

    @RequestMapping("/findById")
    public Result findById(Integer memberId) {
        try {
            PeopleClassView view = peopleClassService.findViewByMemberId(memberId);
            return new Result(true, MessageConstant.GET_PEOPLE_CLASS_SUCCESS, view);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.GET_PEOPLE_CLASS_FAIL);
        }
    }

    @RequestMapping("/update")
    public Result update(@RequestBody PeopleClass peopleClass) {
        try {
            peopleClassService.saveOrUpdate(peopleClass);
            return new Result(true, MessageConstant.EDIT_PEOPLE_CLASS_SUCCESS);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.EDIT_PEOPLE_CLASS_FAIL);
        }
    }

    @RequestMapping("/add")
    public Result add(@RequestBody PeopleClass peopleClass) {
        try {
            peopleClassService.saveOrUpdate(peopleClass);
            return new Result(true, MessageConstant.ADD_PEOPLE_CLASS_SUCCESS);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.ADD_PEOPLE_CLASS_FAIL);
        }
    }

    @RequestMapping("/delete")
    public Result delete(Integer memberId) {
        try {
            peopleClassService.deleteByMemberId(memberId);
            return new Result(true, MessageConstant.DELETE_PEOPLE_CLASS_SUCCESS);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.DELETE_PEOPLE_CLASS_FAIL);
        }
    }
}
