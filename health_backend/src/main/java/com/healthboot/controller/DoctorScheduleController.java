package com.healthboot.controller;

import org.apache.dubbo.config.annotation.Reference;
import com.healthboot.constant.MessageConstant;
import com.healthboot.dto.DoctorScheduleRequest;
import com.healthboot.dto.DoctorScheduleResponse;
import com.healthboot.entity.Result;
import com.healthboot.service.DoctorScheduleService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/schedule")
public class DoctorScheduleController {

    @Reference
    private DoctorScheduleService doctorScheduleService;

    @PostMapping("/aiGenerate")
    public Result aiGenerate(@RequestBody DoctorScheduleRequest request) {
        try {
            DoctorScheduleResponse response = doctorScheduleService.generateSchedule(request);
            return new Result(true, MessageConstant.AI_SCHEDULE_SUCCESS, response);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.AI_SCHEDULE_FAIL);
        }
    }
}
