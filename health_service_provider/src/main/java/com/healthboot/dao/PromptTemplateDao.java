package com.healthboot.dao;

import com.github.pagehelper.Page;
import com.healthboot.pojo.PromptTemplate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface PromptTemplateDao {

    Page<PromptTemplate> findByPage(@Param("keyword") String keyword,
                                    @Param("enabled") Integer enabled,
                                    @Param("scene") String scene);

    PromptTemplate findById(@Param("id") Integer id);

    PromptTemplate findByCode(@Param("code") String code);

    List<PromptTemplate> findEnabledByScene(@Param("scene") String scene);

    int insert(PromptTemplate template);

    int update(PromptTemplate template);

    int deleteById(@Param("id") Integer id);
}

