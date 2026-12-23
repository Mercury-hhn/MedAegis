package com.healthboot.dao;

import com.healthboot.pojo.SystemSetting;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SystemSettingDao {

    List<SystemSetting> findAll();

    SystemSetting findByKey(@Param("settingKey") String settingKey);

    int insert(SystemSetting setting);

    int update(SystemSetting setting);
}
