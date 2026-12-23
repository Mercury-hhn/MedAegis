package com.healthboot.dao;

import com.healthboot.pojo.OutboxEvent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

@Mapper
public interface OutboxEventDao {

    int insertIgnore(OutboxEvent event);

    List<OutboxEvent> findDueEvents(@Param("now") Date now, @Param("limit") int limit);

    int claimForProcessing(@Param("id") Long id);

    int markSent(@Param("id") Long id, @Param("sentTime") Date sentTime);

    int markRetry(@Param("id") Long id,
                  @Param("retryCount") int retryCount,
                  @Param("nextRetryTime") Date nextRetryTime,
                  @Param("lastError") String lastError);

    int markDead(@Param("id") Long id,
                 @Param("retryCount") int retryCount,
                 @Param("lastError") String lastError);

    OutboxEvent findByEventKey(@Param("eventKey") String eventKey);
}
