package com.healthboot.controller;

import com.healthboot.entity.PageResult;
import com.healthboot.entity.Result;
import com.healthboot.pojo.MessageTemplate;
import com.healthboot.service.NotificationAdminService;
import org.apache.dubbo.config.annotation.Reference;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/notification")
public class NotificationController {

    @Reference
    private NotificationAdminService notificationAdminService;

    @RequestMapping("/template/list")
    public Result templateList(Integer page,
                               Integer pageSize,
                               String keyword,
                               Integer enabled,
                               String channel,
                               String category) {
        try {
            PageResult data = notificationAdminService.listTemplates(page, pageSize, keyword, enabled, channel, category);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败：" + e.getMessage());
        }
    }

    @RequestMapping("/template/save")
    public Result templateSave(@RequestBody MessageTemplate template) {
        try {
            notificationAdminService.saveTemplate(template);
            return new Result(true, "保存成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "保存失败：" + e.getMessage());
        }
    }

    @RequestMapping("/template/delete")
    public Result templateDelete(Integer id) {
        try {
            notificationAdminService.deleteTemplate(id);
            return new Result(true, "删除成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "删除失败：" + e.getMessage());
        }
    }

    @RequestMapping("/log/list")
    public Result sendLogList(Integer page,
                              Integer pageSize,
                              String status,
                              String channel,
                              String templateCode,
                              Integer memberId) {
        try {
            PageResult data = notificationAdminService.listSendLogs(page, pageSize, status, channel, templateCode, memberId);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败：" + e.getMessage());
        }
    }

    @RequestMapping("/log/retry")
    public Result retry(Integer logId) {
        try {
            notificationAdminService.retrySendLog(logId);
            return new Result(true, "重发成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "重发失败：" + e.getMessage());
        }
    }
}

