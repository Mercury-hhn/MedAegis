package com.healthboot.dao;

import com.github.pagehelper.Page;
import com.healthboot.pojo.AiCallLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AiCallLogDao {

    int insert(AiCallLog log);

    Page<AiCallLog> findByPage(@Param("scene") String scene,
                               @Param("templateCode") String templateCode,
                               @Param("status") String status,
                               @Param("traceId") String traceId);

    AiCallLog findById(@Param("id") Integer id);

    List<AiCallLog> findRecentLogs(@Param("days") Integer days);
}
