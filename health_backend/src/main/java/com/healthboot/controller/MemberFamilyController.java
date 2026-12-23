package com.healthboot.controller;

import org.apache.dubbo.config.annotation.Reference;
import com.healthboot.constant.MessageConstant;
import com.healthboot.entity.Result;
import com.healthboot.pojo.MemberFamily;
import com.healthboot.service.MemberFamilyService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/memberFamily")
public class MemberFamilyController {

    @Reference
    private MemberFamilyService memberFamilyService;

    @GetMapping("/list")
    public Result list(Integer memberId) {
        try {
            List<MemberFamily> familyList = memberFamilyService.findByMemberId(memberId);
            return new Result(true, MessageConstant.GET_MEMBER_FAMILY_SUCCESS, familyList);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.GET_MEMBER_FAMILY_FAIL);
        }
    }

    @PostMapping("/save")
    public Result save(@RequestBody MemberFamily memberFamily) {
        try {
            memberFamilyService.saveOrUpdate(memberFamily);
            boolean isNew = memberFamily.getId() == null;
            return new Result(true, isNew ? MessageConstant.ADD_MEMBER_FAMILY_SUCCESS : MessageConstant.EDIT_MEMBER_FAMILY_SUCCESS);
        } catch (IllegalArgumentException ex) {
            return new Result(false, ex.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            boolean isNew = memberFamily == null || memberFamily.getId() == null;
            return new Result(false, isNew ? MessageConstant.ADD_MEMBER_FAMILY_FAIL : MessageConstant.EDIT_MEMBER_FAMILY_FAIL);
        }
    }

    @PostMapping("/delete")
    public Result delete(Integer id) {
        try {
            memberFamilyService.deleteById(id);
            return new Result(true, MessageConstant.DELETE_MEMBER_FAMILY_SUCCESS);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.DELETE_MEMBER_FAMILY_FAIL);
        }
    }
}
