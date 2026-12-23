package com.healthboot.service.impl;

import com.healthboot.dao.MemberFeedbackDao;
import com.healthboot.pojo.MemberFeedback;
import com.healthboot.service.MemberFeedbackService;
import org.apache.dubbo.config.annotation.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Service(interfaceClass = MemberFeedbackService.class)
@Transactional
public class MemberFeedbackServiceImpl implements MemberFeedbackService {

    @Autowired(required = false)
    private MemberFeedbackDao memberFeedbackDao;

    @Override
    public Map<String, Object> detail(Integer memberId, String bizType, Integer bizId) {
        Map<String, Object> result = new HashMap<>();
        if (memberId == null || bizId == null || memberFeedbackDao == null) {
            return result;
        }
        String normalizedBizType = normalizeBizType(bizType);
        MemberFeedback feedback = memberFeedbackDao.findByMemberAndBiz(memberId, normalizedBizType, bizId);
        Map<String, Object> summary = memberFeedbackDao.summarizeByBiz(normalizedBizType, bizId);
        result.put("feedback", feedback);
        result.put("summary", summary == null ? new HashMap<String, Object>() : summary);
        return result;
    }

    @Override
    public void saveOrUpdate(Integer memberId, String bizType, Integer bizId, Integer score, String comment) {
        if (memberId == null || bizId == null) {
            throw new IllegalArgumentException("参数不能为空");
        }
        if (memberFeedbackDao == null) {
            throw new IllegalStateException("反馈服务不可用");
        }
        int safeScore = score == null ? 0 : score;
        if (safeScore < 1 || safeScore > 5) {
            throw new IllegalArgumentException("评分范围必须在1-5之间");
        }
        String normalizedBizType = normalizeBizType(bizType);
        String safeComment = comment == null ? "" : comment.trim();
        if (safeComment.length() > 255) {
            safeComment = safeComment.substring(0, 255);
        }

        MemberFeedback existed = memberFeedbackDao.findByMemberAndBiz(memberId, normalizedBizType, bizId);
        Date now = new Date();
        if (existed == null) {
            MemberFeedback feedback = new MemberFeedback();
            feedback.setMemberId(memberId);
            feedback.setBizType(normalizedBizType);
            feedback.setBizId(bizId);
            feedback.setScore(safeScore);
            feedback.setComment(safeComment);
            feedback.setCreatedTime(now);
            feedback.setUpdatedTime(now);
            memberFeedbackDao.insert(feedback);
            return;
        }
        existed.setScore(safeScore);
        existed.setComment(safeComment);
        existed.setUpdatedTime(now);
        memberFeedbackDao.update(existed);
    }

    private String normalizeBizType(String bizType) {
        String value = bizType == null ? "" : bizType.trim().toUpperCase();
        if ("ORDER".equals(value) || "REPORT".equals(value) || "CONSULT".equals(value)) {
            return value;
        }
        throw new IllegalArgumentException("bizType不支持");
    }
}
