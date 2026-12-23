package com.healthboot.service.impl;

import com.healthboot.dao.SystemSettingDao;
import com.healthboot.pojo.SystemSetting;
import com.healthboot.service.SystemSettingService;
import org.apache.dubbo.config.annotation.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;

@Service(interfaceClass = SystemSettingService.class)
@Transactional
public class SystemSettingServiceImpl implements SystemSettingService {

    @Autowired
    private SystemSettingDao systemSettingDao;

    @Override
    public List<SystemSetting> listAll() {
        List<SystemSetting> settings = systemSettingDao.findAll();
        return settings == null ? Collections.<SystemSetting>emptyList() : settings;
    }

    @Override
    public String getValue(String settingKey, String defaultValue) {
        if (!StringUtils.hasText(settingKey)) {
            return defaultValue;
        }
        SystemSetting setting = systemSettingDao.findByKey(settingKey.trim());
        if (setting == null || !StringUtils.hasText(setting.getSettingValue())) {
            return defaultValue;
        }
        return setting.getSettingValue().trim();
    }

    @Override
    public void saveOrUpdate(SystemSetting setting) {
        if (setting == null || !StringUtils.hasText(setting.getSettingKey())) {
            throw new IllegalArgumentException("配置键不能为空");
        }
        if (setting.getSettingValue() == null) {
            setting.setSettingValue("");
        }
        setting.setSettingKey(setting.getSettingKey().trim());
        SystemSetting existed = systemSettingDao.findByKey(setting.getSettingKey());
        if (existed == null) {
            systemSettingDao.insert(setting);
            return;
        }
        existed.setSettingValue(setting.getSettingValue());
        existed.setRemark(setting.getRemark());
        systemSettingDao.update(existed);
    }
}
