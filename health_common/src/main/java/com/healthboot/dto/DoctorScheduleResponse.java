package com.healthboot.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class DoctorScheduleResponse implements Serializable {
    private List<Assignment> assignments = new ArrayList<>();
    private String strategy;
    private String message;

    public List<Assignment> getAssignments() {
        return assignments;
    }

    public void setAssignments(List<Assignment> assignments) {
        this.assignments = assignments;
    }

    public String getStrategy() {
        return strategy;
    }

    public void setStrategy(String strategy) {
        this.strategy = strategy;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public static class Assignment implements Serializable {
        private String date;
        private String slot;
        private String doctor;

        public Assignment() {
        }

        public Assignment(String date, String slot, String doctor) {
            this.date = date;
            this.slot = slot;
            this.doctor = doctor;
        }

        public String getDate() {
            return date;
        }

        public void setDate(String date) {
            this.date = date;
        }

        public String getSlot() {
            return slot;
        }

        public void setSlot(String slot) {
            this.slot = slot;
        }

        public String getDoctor() {
            return doctor;
        }

        public void setDoctor(String doctor) {
            this.doctor = doctor;
        }
    }
}
