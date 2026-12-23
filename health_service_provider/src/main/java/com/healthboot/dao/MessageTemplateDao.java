package com.healthboot.dao;

import com.github.pagehelper.Page;
import com.healthboot.pojo.MessageTemplate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface MessageTemplateDao {

    Page<MessageTemplate> findByPage(@Param("keyword") String keyword,
                                     @Param("enabled") Integer enabled,
                                     @Param("channel") String channel,
                                     @Param("category") String category);

    MessageTemplate findById(@Param("id") Integer id);

    MessageTemplate findByCode(@Param("code") String code);

    int insert(MessageTemplate template);

    int update(MessageTemplate template);

    int deleteById(@Param("id") Integer id);
}

