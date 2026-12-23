package com.healthboot.controller;

import com.healthboot.dto.DoctorScheduleSaveRequest;
import com.healthboot.dto.DoctorScheduleResponse;
import com.healthboot.entity.PageResult;
import com.healthboot.entity.Result;
import com.healthboot.pojo.Department;
import com.healthboot.pojo.Doctor;
import com.healthboot.service.ResourceManageService;
import org.apache.dubbo.config.annotation.Reference;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/resource")
public class ResourceManageController {

    @Reference
    private ResourceManageService resourceManageService;

    // -------------------- Department --------------------

    @RequestMapping("/department/list")
    public Result departmentList(Integer page, Integer pageSize, String keyword) {
        try {
            PageResult data = resourceManageService.listDepartments(page, pageSize, keyword);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败：" + e.getMessage());
        }
    }

    @RequestMapping("/department/save")
    public Result departmentSave(@RequestBody Department department) {
        try {
            resourceManageService.saveDepartment(department);
            return new Result(true, "保存成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "保存失败：" + e.getMessage());
        }
    }

    @RequestMapping("/department/delete")
    public Result departmentDelete(Integer id) {
        try {
            resourceManageService.deleteDepartment(id);
            return new Result(true, "删除成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "删除失败：" + e.getMessage());
        }
    }

    @RequestMapping("/department/all")
    public Result departmentAll() {
        try {
            List<Department> data = resourceManageService.findAllDepartments();
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败：" + e.getMessage());
        }
    }

    // -------------------- Doctor --------------------

    @RequestMapping("/doctor/list")
    public Result doctorList(Integer page, Integer pageSize, String keyword, Integer departmentId) {
        try {
            PageResult data = resourceManageService.listDoctors(page, pageSize, keyword, departmentId);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败：" + e.getMessage());
        }
    }

    @RequestMapping("/doctor/save")
    public Result doctorSave(@RequestBody Doctor doctor) {
        try {
            resourceManageService.saveDoctor(doctor);
            return new Result(true, "保存成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "保存失败：" + e.getMessage());
        }
    }

    @RequestMapping("/doctor/delete")
    public Result doctorDelete(Integer id) {
        try {
            resourceManageService.deleteDoctor(id);
            return new Result(true, "删除成功");
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "删除失败：" + e.getMessage());
        }
    }

    @RequestMapping("/doctor/byDepartment")
    public Result doctorByDepartment(Integer departmentId) {
        try {
            List<Doctor> data = resourceManageService.findDoctorsByDepartment(departmentId);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败：" + e.getMessage());
        }
    }

    // -------------------- Schedule --------------------

    @RequestMapping("/schedule/list")
    public Result scheduleList(Integer page,
                               Integer pageSize,
                               Integer departmentId,
                               Integer doctorId,
                               String startDate,
                               String endDate) {
        try {
            PageResult data = resourceManageService.listSchedules(page, pageSize, departmentId, doctorId, startDate, endDate);
            return new Result(true, "查询成功", data);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "查询失败：" + e.getMessage());
        }
    }

    @RequestMapping("/schedule/saveGenerated")
    public Result scheduleSaveGenerated(@RequestBody DoctorScheduleSaveRequest request) {
        try {
            Integer departmentId = request == null ? null : request.getDepartmentId();
            Integer defaultCapacity = request == null ? null : request.getDefaultCapacity();
            List<DoctorScheduleResponse.Assignment> assignments = request == null ? null : request.getAssignments();
            return resourceManageService.saveGeneratedSchedule(departmentId, defaultCapacity, assignments);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "保存失败：" + e.getMessage());
        }
    }

    @RequestMapping("/schedule/updateCapacity")
    public Result scheduleUpdateCapacity(Integer scheduleId, Integer capacity) {
        try {
            return resourceManageService.updateScheduleCapacity(scheduleId, capacity);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, "保存失败：" + e.getMessage());
        }
    }
}
