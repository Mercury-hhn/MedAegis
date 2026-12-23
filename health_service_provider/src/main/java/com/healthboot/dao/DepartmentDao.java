package com.healthboot.dao;

import com.github.pagehelper.Page;
import com.healthboot.pojo.Department;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface DepartmentDao {

    Page<Department> findByPage(@Param("keyword") String keyword);

    List<Department> findAll();

    Department findById(@Param("id") Integer id);

    Department findByName(@Param("name") String name);

    int insert(Department department);

    int update(Department department);

    int deleteById(@Param("id") Integer id);
}

