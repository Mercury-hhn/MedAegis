package com.healthboot.dao;

import com.github.pagehelper.Page;
import com.healthboot.pojo.DoctorSchedule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Map;

@Mapper
public interface DoctorScheduleDao {

    Page<Map<String, Object>> findByPage(@Param("departmentId") Integer departmentId,
                                         @Param("doctorId") Integer doctorId,
                                         @Param("startDate") String startDate,
                                         @Param("endDate") String endDate);

    int insertBatch(@Param("list") List<DoctorSchedule> list);

    DoctorSchedule findById(@Param("id") Integer id);

    int updateCapacityById(@Param("id") Integer id, @Param("capacity") Integer capacity);

    Integer sumCapacityByDate(@Param("scheduleDate") Date scheduleDate);
}
