package com.healthboot.controller;

import com.healthboot.entity.Result;
import com.healthboot.pojo.SystemSetting;
import com.healthboot.service.SystemSettingService;
import org.apache.dubbo.config.annotation.Reference;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/systemSetting")
public class SystemSettingController {

    @Reference
    private SystemSettingService systemSettingService;

    @RequestMapping("/list")
    public Result list() {
        try {
            return new Result(true, "查询成功", systemSettingService.listAll());
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败");
        }
    }

    @RequestMapping("/upsert")
    public Result upsert(@RequestBody Map<String, Object> payload) {
        try {
            String settingKey = payload == null ? null : toText(payload.get("settingKey"));
            if (!StringUtils.hasText(settingKey)) {
                return new Result(false, "配置键不能为空");
            }
            SystemSetting setting = new SystemSetting();
            setting.setSettingKey(settingKey.trim());
            setting.setSettingValue(payload == null ? "" : toText(payload.get("settingValue")));
            setting.setRemark(payload == null ? "" : toText(payload.get("remark")));
            systemSettingService.saveOrUpdate(setting);
            return new Result(true, "保存成功");
        } catch (IllegalArgumentException ex) {
            return new Result(false, ex.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "保存失败");
        }
    }

    private String toText(Object value) {
        return value == null ? "" : String.valueOf(value);
    }
}
