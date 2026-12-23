package com.healthboot.service;

import com.healthboot.dto.DoctorScheduleResponse;
import com.healthboot.entity.PageResult;
import com.healthboot.entity.Result;
import com.healthboot.pojo.Department;
import com.healthboot.pojo.Doctor;

import java.util.List;

/**
 * A10: 机构与资源管理（科室/医生/排班）
 */
public interface ResourceManageService {

    PageResult listDepartments(Integer page, Integer pageSize, String keyword);

    void saveDepartment(Department department);

    void deleteDepartment(Integer id);

    List<Department> findAllDepartments();

    PageResult listDoctors(Integer page, Integer pageSize, String keyword, Integer departmentId);

    void saveDoctor(Doctor doctor);

    void deleteDoctor(Integer id);

    List<Doctor> findDoctorsByDepartment(Integer departmentId);

    PageResult listSchedules(Integer page,
                             Integer pageSize,
                             Integer departmentId,
                             Integer doctorId,
                             String startDate,
                             String endDate);

    Result saveGeneratedSchedule(Integer departmentId, Integer defaultCapacity, List<DoctorScheduleResponse.Assignment> assignments);

    Result updateScheduleCapacity(Integer scheduleId, Integer capacity);
}
