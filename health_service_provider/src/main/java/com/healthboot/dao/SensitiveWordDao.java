package com.healthboot.dao;

import com.github.pagehelper.Page;
import com.healthboot.pojo.SensitiveWord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SensitiveWordDao {

    Page<SensitiveWord> findByPage(@Param("keyword") String keyword,
                                   @Param("enabled") Integer enabled,
                                   @Param("level") String level);

    List<SensitiveWord> findAllEnabled();

    SensitiveWord findById(@Param("id") Integer id);

    SensitiveWord findByWord(@Param("word") String word);

    int insert(SensitiveWord word);

    int update(SensitiveWord word);

    int deleteById(@Param("id") Integer id);
}

