package com.healthboot.service;

import com.healthboot.dto.RecommendationPlan;

public interface RecommendationService {
    RecommendationPlan generatePlan(Integer memberId);
}
