package com.healthboot.service.impl;

import com.healthboot.dao.ConsultDao;
import com.healthboot.dao.MemberDao;
import com.healthboot.dao.UserDao;
import com.healthboot.pojo.ConsultMessage;
import com.healthboot.pojo.ConsultSession;
import com.healthboot.pojo.Member;
import com.healthboot.pojo.User;
import com.healthboot.service.ConsultService;
import org.apache.dubbo.config.annotation.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service(interfaceClass = ConsultService.class)
@Transactional
public class ConsultServiceImpl implements ConsultService {

    @Autowired
    private ConsultDao consultDao;

    @Autowired
    private MemberDao memberDao;

    @Autowired(required = false)
    private UserDao userDao;

    @Autowired(required = false)
    private NotificationSender notificationSender;

    @Override
    public Map<String, Object> openSession(Integer memberId, String managerName) {
        if (memberId == null) {
            throw new IllegalArgumentException("memberId is required");
        }
        if (managerName == null || managerName.trim().length() == 0) {
            Member member = memberDao.findMemberById(memberId);
            if (member != null && member.getHealthmanager() != null && member.getHealthmanager().trim().length() > 0) {
                managerName = member.getHealthmanager().trim();
            } else {
                managerName = "admin";
            }
        }
        if ("管理员".equals(managerName) || "健康管理师".equals(managerName)) {
            managerName = "admin";
        }

        ConsultSession session = consultDao.findByMemberAndManager(memberId, managerName);
        if (session == null) {
            session = new ConsultSession();
            session.setMemberId(memberId);
            session.setManagerName(managerName);
            session.setStatus("OPEN");
            session.setPriority("NORMAL");
            session.setTicketNo(buildTicketNo());
            consultDao.addSession(session);
        }

        return buildSessionSummary(session);
    }

    @Override
    public void updateSessionPriority(Integer sessionId, String priority) {
        if (sessionId == null) {
            throw new IllegalArgumentException("sessionId is required");
        }
        consultDao.updateSessionPriority(sessionId, normalizePriority(priority));
    }

    @Override
    public void sendMessage(Integer sessionId, String senderRole, Integer senderId, String senderName, String content) {
        if (sessionId == null) {
            throw new IllegalArgumentException("sessionId is required");
        }
        if (content == null || content.trim().length() == 0) {
            throw new IllegalArgumentException("content is required");
        }
        ConsultSession session = consultDao.findSessionById(sessionId);
        if (session == null) {
            throw new IllegalArgumentException("session not found");
        }

        ConsultMessage message = new ConsultMessage();
        message.setSessionId(sessionId);
        message.setSenderRole(senderRole == null || senderRole.trim().length() == 0 ? "MEMBER" : senderRole.trim());
        message.setSenderId(senderId);
        message.setSenderName(senderName == null ? "" : senderName.trim());
        message.setContent(content.trim());
        message.setIsRead(0);
        consultDao.addMessage(message);
        consultDao.updateSessionLastTime(sessionId, message.getSenderRole());

        if (!"MEMBER".equalsIgnoreCase(message.getSenderRole())) {
            notifyMemberReply(session, message);
        }
    }

    @Override
    public Map<String, Object> getManagerProfile(Integer memberId) {
        if (memberId == null) {
            throw new IllegalArgumentException("memberId is required");
        }
        Member member = memberDao.findMemberById(memberId);
        String managerName = member == null ? null : member.getHealthmanager();
        if (managerName == null || managerName.trim().isEmpty()) {
            managerName = "admin";
        }
        managerName = normalizeManagerName(managerName);
        List<Map<String, Object>> sessions = consultDao.listMemberSessions(memberId);
        Map<String, Object> latest = (sessions == null || sessions.isEmpty()) ? null : sessions.get(0);
        Map<String, Object> result = new HashMap<>();
        result.put("managerName", displayManagerName(managerName));
        result.put("managerPhone", findManagerPhone(managerName));
        result.put("onlineStatus", latest != null && "OPEN".equals(String.valueOf(latest.get("status"))) ? "在线" : "待沟通");
        result.put("lastReplyTime", latest == null ? null : latest.get("lastReplyTime"));
        result.put("latestContent", latest == null ? "" : latest.get("latestContent"));
        result.put("sessionId", latest == null ? null : latest.get("id"));
        result.put("ticketNo", latest == null ? "" : latest.get("ticketNo"));
        return result;
    }

    @Override
    public List<Map<String, Object>> listMemberSessions(Integer memberId) {
        if (memberId == null) {
            throw new IllegalArgumentException("memberId is required");
        }
        return consultDao.listMemberSessions(memberId);
    }

    @Override
    public List<Map<String, Object>> listManagerSessions(String managerName) {
        if (managerName == null || managerName.trim().length() == 0) {
            return consultDao.listManagerSessions(null);
        }
        return consultDao.listManagerSessions(managerName.trim());
    }

    @Override
    public List<Map<String, Object>> listMessages(Integer sessionId) {
        if (sessionId == null) {
            throw new IllegalArgumentException("sessionId is required");
        }
        return consultDao.listMessages(sessionId);
    }

    @Override
    public void markMessagesRead(Integer sessionId, String readerRole) {
        if (sessionId == null) {
            throw new IllegalArgumentException("sessionId is required");
        }
        consultDao.markMessagesRead(sessionId, readerRole);
    }

    @Override
    public void closeSession(Integer sessionId) {
        if (sessionId == null) {
            throw new IllegalArgumentException("sessionId is required");
        }
        consultDao.closeSession(sessionId);
    }

    private void notifyMemberReply(ConsultSession session, ConsultMessage message) {
        if (session == null || session.getMemberId() == null || notificationSender == null || message == null) {
            return;
        }
        String senderName = message.getSenderName() == null ? "" : message.getSenderName().trim();
        if (senderName.isEmpty() || "admin".equalsIgnoreCase(senderName)) {
            senderName = "健康管理师";
        }
        String content = message.getContent() == null ? "" : message.getContent().trim();
        if (content.length() > 100) {
            content = content.substring(0, 100) + "...";
        }
        notificationSender.sendInAppTemplate(session.getMemberId(),
                "CONSULT_REPLY",
                varsOf("senderName", senderName, "content", content),
                "CONSULT",
                "健康管理师回复",
                senderName + "回复了你的留言：" + content,
                "CONSULT_CENTER",
                session.getId(),
                "/pages/consult_center.html");
    }

    private Map<String, Object> varsOf(Object... kv) {
        Map<String, Object> vars = new HashMap<>();
        if (kv == null) {
            return vars;
        }
        for (int i = 0; i + 1 < kv.length; i += 2) {
            Object key = kv[i];
            if (key == null) {
                continue;
            }
            String name = String.valueOf(key).trim();
            if (name.isEmpty()) {
                continue;
            }
            vars.put(name, kv[i + 1] == null ? "" : kv[i + 1]);
        }
        return vars;
    }

    private Map<String, Object> buildSessionSummary(ConsultSession session) {
        Map<String, Object> data = new HashMap<>();
        if (session == null) {
            return data;
        }
        String managerName = normalizeManagerName(session.getManagerName());
        data.put("sessionId", session.getId());
        data.put("memberId", session.getMemberId());
        data.put("managerName", managerName);
        data.put("displayManagerName", displayManagerName(managerName));
        data.put("status", session.getStatus());
        data.put("priority", normalizePriority(session.getPriority()));
        data.put("ticketNo", session.getTicketNo());
        data.put("lastReplyTime", session.getLastReplyTime());
        data.put("managerPhone", findManagerPhone(managerName));
        return data;
    }

    private String buildTicketNo() {
        java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat("yyyyMMdd");
        return "CS" + fmt.format(new java.util.Date()) + UUID.randomUUID().toString().replace("-", "").substring(0, 4).toUpperCase();
    }

    private String normalizePriority(String priority) {
        String value = priority == null ? "" : priority.trim().toUpperCase();
        return "URGENT".equals(value) ? "URGENT" : "NORMAL";
    }

    private String normalizeManagerName(String managerName) {
        String value = managerName == null ? "" : managerName.trim();
        if (value.isEmpty() || "管理员".equals(value) || "健康管理师".equals(value)) {
            return "admin";
        }
        return value;
    }

    private String displayManagerName(String managerName) {
        if (managerName == null || managerName.trim().isEmpty() || "admin".equalsIgnoreCase(managerName.trim())) {
            return "健康管理师";
        }
        return managerName.trim();
    }

    private String findManagerPhone(String managerName) {
        if (userDao == null) {
            return "";
        }
        try {
            User manager = userDao.findByUsername(normalizeManagerName(managerName));
            return manager == null || manager.getTelephone() == null ? "" : manager.getTelephone().trim();
        } catch (Exception ignored) {
            return "";
        }
    }
}
