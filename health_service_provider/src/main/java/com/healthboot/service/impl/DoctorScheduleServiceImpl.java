package com.healthboot.service.impl;

import org.apache.dubbo.config.annotation.Service;
import com.healthboot.dto.DoctorScheduleRequest;
import com.healthboot.dto.DoctorScheduleResponse;
import com.healthboot.service.DoctorScheduleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service(interfaceClass = DoctorScheduleService.class)
@Transactional
public class DoctorScheduleServiceImpl implements DoctorScheduleService {

    @Autowired(required = false)
    private AiSchedulingClient aiSchedulingClient;

    @Override
    public DoctorScheduleResponse generateSchedule(DoctorScheduleRequest request) {
        if (request == null || CollectionUtils.isEmpty(request.getDoctors()) || CollectionUtils.isEmpty(request.getDates())) {
            throw new IllegalArgumentException("医生列表和排班日期不能为空");
        }
        try {
            if (aiSchedulingClient == null) {
                throw new IllegalStateException("aiSchedulingClient not configured");
            }
            return aiSchedulingClient.call(request);
        } catch (Exception ex) {
            // 回退到本地轮询算法
            DoctorScheduleResponse fallback = roundRobinSchedule(request);
            fallback.setStrategy("round-robin");
            fallback.setMessage("AI 调用失败，使用轮询算法生成排班：" + ex.getMessage());
            return fallback;
        }
    }

    private DoctorScheduleResponse roundRobinSchedule(DoctorScheduleRequest request) {
        List<String> doctors = request.getDoctors();
        List<String> dates = request.getDates();
        int slotsPerDay = Math.max(1, request.getSlotsPerDay());
        DoctorScheduleResponse response = new DoctorScheduleResponse();
        List<DoctorScheduleResponse.Assignment> assignments = new ArrayList<>();
        String[] slotNames = buildSlotNames(slotsPerDay);
        int index = 0;
        for (String date : dates) {
            for (String slot : slotNames) {
                String doctor = doctors.get(index % doctors.size());
                assignments.add(new DoctorScheduleResponse.Assignment(date, slot, doctor));
                index++;
            }
        }
        response.setAssignments(assignments);
        return response;
    }

    private String[] buildSlotNames(int slotsPerDay) {
        String[] defaults = {"上午", "下午", "夜间"};
        if (slotsPerDay <= defaults.length) {
            String[] result = new String[slotsPerDay];
            System.arraycopy(defaults, 0, result, 0, slotsPerDay);
            return result;
        }
        String[] result = new String[slotsPerDay];
        for (int i = 0; i < slotsPerDay; i++) {
            if (i < defaults.length) {
                result[i] = defaults[i];
            } else {
                result[i] = "时段" + (i + 1) + "(" + LocalTime.of(8 + i * 2 % 12, 0) + ")";
            }
        }
        return result;
    }
}
