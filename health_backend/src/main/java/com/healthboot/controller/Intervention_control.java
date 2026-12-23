package com.healthboot.controller;

import org.apache.dubbo.config.annotation.Reference;
import com.healthboot.constant.MessageConstant;
import com.healthboot.entity.PageResult;
import com.healthboot.entity.QueryPageBean;
import com.healthboot.entity.Result;
import com.healthboot.pojo.InterventionFeedback;
import com.healthboot.pojo.InterventionPlanRecord;
import com.healthboot.service.Intervention_controlService;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * ��Ԥ����̨
 */
@RestController
@RequestMapping("/intervention_control")
public class Intervention_control {
    @Reference
    private Intervention_controlService interventionControlService;

    /**
     * ��ҳ��ѯ
     *
     * @param queryPageBean  ǰ�˵�������Ϣ
     * @return  ���ز�ѯ��� �ͷ�ҳ������
     */
    @RequestMapping("/findPage")
    public PageResult findPage(@RequestBody QueryPageBean queryPageBean) {
        return interventionControlService.findPage(queryPageBean);
    }

    /**
     * �༭��Ԥ����
     */
    @RequestMapping("/edit")
    public Result edit(@RequestBody Map<String, Object> formData) {
        try {
            interventionControlService.edit(formData);
            return new Result(true, MessageConstant.EDIT_INTERVENTION_SUCCESS);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.EDIT_INTERVENTION_FAIL);
        }
    }

    @RequestMapping("/latest")
    public Result latest(Integer memberId) {
        try {
            InterventionPlanRecord data = interventionControlService.findLatestRecord(memberId);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/history")
    public Result history(Integer memberId) {
        try {
            List<InterventionPlanRecord> data = interventionControlService.findRecordHistory(memberId);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/feedback")
    public Result feedback(Integer memberId) {
        try {
            List<InterventionFeedback> data = interventionControlService.findFeedbackByMember(memberId);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/closePlan")
    public Result closePlan(@RequestBody Map<String, Object> payload) {
        if (payload == null) {
            return new Result(false, "参数不能为空");
        }
        Object memberIdValue = payload.get("memberId");
        if (memberIdValue == null) {
            return new Result(false, "memberId不能为空");
        }
        Integer memberId = Integer.valueOf(String.valueOf(memberIdValue));
        Integer goalAchieved = payload.get("goalAchieved") == null ? 0 : Integer.valueOf(String.valueOf(payload.get("goalAchieved")));
        String achievedNote = payload.get("achievedNote") == null ? "" : String.valueOf(payload.get("achievedNote"));
        String closeReason = payload.get("closeReason") == null ? "" : String.valueOf(payload.get("closeReason"));
        if (!StringUtils.hasText(closeReason)) {
            return new Result(false, "关闭原因不能为空");
        }
        try {
            interventionControlService.closePlan(memberId, goalAchieved, achievedNote, closeReason, currentUsername());
            return new Result(true, "关闭成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "关闭失败: " + e.getMessage());
        }
    }

    private String currentUsername() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof User) {
            return ((User) principal).getUsername();
        }
        return String.valueOf(principal);
    }
}
