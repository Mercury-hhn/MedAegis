package com.healthboot.dto;

import java.io.Serializable;
import java.util.List;

public class RecommendationPlan implements Serializable {
    private Integer memberId;
    private List<String> suggestedPackages;
    private String dietAdvice;
    private String sportAdvice;
    private String followUpSchedule;

    public Integer getMemberId() {
        return memberId;
    }

    public void setMemberId(Integer memberId) {
        this.memberId = memberId;
    }

    public List<String> getSuggestedPackages() {
        return suggestedPackages;
    }

    public void setSuggestedPackages(List<String> suggestedPackages) {
        this.suggestedPackages = suggestedPackages;
    }

    public String getDietAdvice() {
        return dietAdvice;
    }

    public void setDietAdvice(String dietAdvice) {
        this.dietAdvice = dietAdvice;
    }

    public String getSportAdvice() {
        return sportAdvice;
    }

    public void setSportAdvice(String sportAdvice) {
        this.sportAdvice = sportAdvice;
    }

    public String getFollowUpSchedule() {
        return followUpSchedule;
    }

    public void setFollowUpSchedule(String followUpSchedule) {
        this.followUpSchedule = followUpSchedule;
    }
}
