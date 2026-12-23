package com.healthboot.service;

import com.healthboot.dto.DoctorScheduleRequest;
import com.healthboot.dto.DoctorScheduleResponse;

public interface DoctorScheduleService {
    DoctorScheduleResponse generateSchedule(DoctorScheduleRequest request);
}
