package com.healthboot.service;

import com.healthboot.pojo.SystemSetting;

import java.util.List;

public interface SystemSettingService {

    List<SystemSetting> listAll();

    String getValue(String settingKey, String defaultValue);

    void saveOrUpdate(SystemSetting setting);
}
