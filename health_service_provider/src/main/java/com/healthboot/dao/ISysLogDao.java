package com.healthboot.dao;

import com.github.pagehelper.Page;
import com.healthboot.pojo.Syslog;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface ISysLogDao {

    void insert(Syslog syslog);

    Page<Syslog> selectAll(String queryString);

    void deleteById(String id);
}
