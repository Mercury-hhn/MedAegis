package com.healthboot.dao;

import com.github.pagehelper.Page;
import com.healthboot.pojo.MessageSendLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

@Mapper
public interface MessageSendLogDao {

    Page<MessageSendLog> findByPage(@Param("status") String status,
                                    @Param("channel") String channel,
                                    @Param("templateCode") String templateCode,
                                    @Param("memberId") Integer memberId);

    MessageSendLog findById(@Param("id") Integer id);

    int insert(MessageSendLog log);

    int updateAfterSend(@Param("id") Integer id,
                        @Param("status") String status,
                        @Param("failReason") String failReason,
                        @Param("retryCount") Integer retryCount,
                        @Param("lastRetryTime") Date lastRetryTime);

    List<Integer> findNeedRetryIds(@Param("channel") String channel,
                                  @Param("maxRetryCount") Integer maxRetryCount,
                                  @Param("minIntervalMinutes") Integer minIntervalMinutes,
                                  @Param("limit") Integer limit);
}
