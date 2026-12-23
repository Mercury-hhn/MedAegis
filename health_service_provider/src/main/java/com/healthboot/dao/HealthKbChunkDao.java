package com.healthboot.dao;

import com.github.pagehelper.Page;
import com.healthboot.pojo.HealthKbChunk;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface HealthKbChunkDao {

    List<HealthKbChunk> findAllEnabled();

    Page<HealthKbChunk> findByPage(@Param("keyword") String keyword,
                                   @Param("category") String category,
                                   @Param("enabled") Integer enabled);

    List<HealthKbChunk> findByCategory(@Param("category") String category);

    HealthKbChunk findById(@Param("id") Integer id);

    HealthKbChunk findByDocCode(@Param("docCode") String docCode);

    int insert(HealthKbChunk chunk);

    int update(HealthKbChunk chunk);

    int deleteById(@Param("id") Integer id);
}
