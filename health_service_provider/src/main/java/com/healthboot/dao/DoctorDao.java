package com.healthboot.dao;

import com.github.pagehelper.Page;
import com.healthboot.pojo.Doctor;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface DoctorDao {

    Page<Map<String, Object>> findByPage(@Param("keyword") String keyword,
                                         @Param("departmentId") Integer departmentId);

    Doctor findById(@Param("id") Integer id);

    List<Doctor> findByDepartment(@Param("departmentId") Integer departmentId);

    int insert(Doctor doctor);

    int update(Doctor doctor);

    int deleteById(@Param("id") Integer id);
}

