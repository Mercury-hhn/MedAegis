package com.healthboot.dto;

import java.io.Serializable;
import java.util.List;

/**
 * A10: 排班结果落库请求
 */
public class DoctorScheduleSaveRequest implements Serializable {
    private Integer departmentId;
    /**
     * 默认容量：用于将 AI 生成的排班记录落库时写入 t_doctor_schedule.capacity
     */
    private Integer defaultCapacity;
    private List<DoctorScheduleResponse.Assignment> assignments;

    public Integer getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(Integer departmentId) {
        this.departmentId = departmentId;
    }

    public List<DoctorScheduleResponse.Assignment> getAssignments() {
        return assignments;
    }

    public void setAssignments(List<DoctorScheduleResponse.Assignment> assignments) {
        this.assignments = assignments;
    }

    public Integer getDefaultCapacity() {
        return defaultCapacity;
    }

    public void setDefaultCapacity(Integer defaultCapacity) {
        this.defaultCapacity = defaultCapacity;
    }
}
