package com.healthboot.dao;

import com.healthboot.pojo.ConsultMessage;
import com.healthboot.pojo.ConsultSession;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface ConsultDao {
    ConsultSession findByMemberAndManager(@Param("memberId") Integer memberId, @Param("managerName") String managerName);

    void addSession(ConsultSession session);

    ConsultSession findSessionById(@Param("sessionId") Integer sessionId);

    void updateSessionLastTime(@Param("sessionId") Integer sessionId, @Param("senderRole") String senderRole);

    void updateSessionPriority(@Param("sessionId") Integer sessionId, @Param("priority") String priority);

    void closeSession(@Param("sessionId") Integer sessionId);

    void addMessage(ConsultMessage message);

    List<Map<String, Object>> listMessages(@Param("sessionId") Integer sessionId);

    List<Map<String, Object>> listMemberSessions(@Param("memberId") Integer memberId);

    List<Map<String, Object>> listManagerSessions(@Param("managerName") String managerName);

    void markMessagesRead(@Param("sessionId") Integer sessionId, @Param("readerRole") String readerRole);
}
