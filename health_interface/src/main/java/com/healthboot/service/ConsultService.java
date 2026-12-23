package com.healthboot.service;

import java.util.List;
import java.util.Map;

public interface ConsultService {
    Map<String, Object> openSession(Integer memberId, String managerName);

    void updateSessionPriority(Integer sessionId, String priority);

    void sendMessage(Integer sessionId, String senderRole, Integer senderId, String senderName, String content);

    Map<String, Object> getManagerProfile(Integer memberId);

    List<Map<String, Object>> listMemberSessions(Integer memberId);

    List<Map<String, Object>> listManagerSessions(String managerName);

    List<Map<String, Object>> listMessages(Integer sessionId);

    void markMessagesRead(Integer sessionId, String readerRole);

    void closeSession(Integer sessionId);
}
