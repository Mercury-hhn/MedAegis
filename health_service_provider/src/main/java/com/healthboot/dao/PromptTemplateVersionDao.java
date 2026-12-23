package com.healthboot.dao;

import com.healthboot.pojo.PromptTemplateVersion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface PromptTemplateVersionDao {

    List<PromptTemplateVersion> findByTemplateCode(@Param("templateCode") String templateCode);

    PromptTemplateVersion findByCodeAndVersion(@Param("templateCode") String templateCode,
                                               @Param("version") Integer version);

    PromptTemplateVersion findActiveByCode(@Param("templateCode") String templateCode);

    Integer findMaxVersionByCode(@Param("templateCode") String templateCode);

    int insert(PromptTemplateVersion version);

    int archiveActiveByCode(@Param("templateCode") String templateCode);

    int activateVersion(@Param("templateCode") String templateCode,
                        @Param("version") Integer version,
                        @Param("publishedBy") String publishedBy,
                        @Param("changeNote") String changeNote);
}
