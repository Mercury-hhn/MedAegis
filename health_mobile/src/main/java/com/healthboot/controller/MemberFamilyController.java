package com.healthboot.controller;

import com.healthboot.entity.Result;
import com.healthboot.pojo.Member;
import com.healthboot.pojo.MemberFamily;
import com.healthboot.pojo.HealthReport;
import com.healthboot.service.MemberFamilyService;
import com.healthboot.service.ReportService;
import org.apache.dubbo.config.annotation.Reference;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

@RestController
@RequestMapping("/member_family")
public class MemberFamilyController {

    @Reference
    private MemberFamilyService memberFamilyService;

    @Reference
    private ReportService reportService;

    @RequestMapping("/myList")
    public Result myList(HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        try {
            List<MemberFamily> list = memberFamilyService.findByMemberId(member.getId());
            return new Result(true, "查询成功", list);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/save")
    public Result save(@RequestBody MemberFamily memberFamily, HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        if (memberFamily == null) {
            return new Result(false, "参数不能为空");
        }
        try {
            memberFamily.setMemberId(member.getId());
            if (memberFamily.getUpdatedBy() == null || memberFamily.getUpdatedBy().trim().isEmpty()) {
                memberFamily.setUpdatedBy(member.getName() == null ? "member" : member.getName());
            }
            memberFamilyService.saveOrUpdate(memberFamily);
            return new Result(true, "保存成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "保存失败: " + e.getMessage());
        }
    }

    @RequestMapping("/delete")
    public Result delete(Integer id, HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        if (id == null) {
            return new Result(false, "id不能为空");
        }
        try {
            memberFamilyService.deleteByIdForMember(member.getId(), id);
            return new Result(true, "删除成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "删除失败: " + e.getMessage());
        }
    }

    @RequestMapping("/reportList")
    public Result reportList(Integer familyId, HttpServletRequest request) {
        Member member = getCurrentMember(request);
        if (member == null) {
            return new Result(false, "登录已过期，请重新登录");
        }
        if (familyId == null) {
            return new Result(false, "familyId不能为空");
        }
        try {
            List<MemberFamily> families = memberFamilyService.findByMemberId(member.getId());
            MemberFamily current = null;
            for (MemberFamily f : families) {
                if (f != null && familyId.equals(f.getId())) {
                    current = f;
                    break;
                }
            }
            if (current == null) {
                return new Result(false, "家属不存在或无权访问");
            }
            if (current.getIdCard() == null || current.getIdCard().trim().isEmpty()) {
                return new Result(false, "该家属未填写身份证号，请先完善资料");
            }
            List<HealthReport> reports = reportService.findHealthReportsByPatient(
                    member.getId(),
                    current.getIdCard(),
                    null, null, null, null, null);
            return new Result(true, "查询成功", reports);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    private Member getCurrentMember(HttpServletRequest request) {
        return (Member) request.getSession().getAttribute("MemberMessage");
    }
}
