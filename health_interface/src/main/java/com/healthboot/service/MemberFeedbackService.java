package com.healthboot.service;

import java.util.Map;

public interface MemberFeedbackService {
    Map<String, Object> detail(Integer memberId, String bizType, Integer bizId);

    void saveOrUpdate(Integer memberId, String bizType, Integer bizId, Integer score, String comment);
}
