package com.healthboot.service;

import com.healthboot.entity.PageResult;
import com.healthboot.entity.QueryPageBean;
import com.healthboot.pojo.Syslog;

import java.text.ParseException;

public interface ISysLogService {
    public void saveLog(Syslog syslog); //保存日志

    PageResult findAll(QueryPageBean queryPageBean) throws ParseException;//查询所有日志

    void deleteById(String id);

    void deleteByIds(String[] id);
}
