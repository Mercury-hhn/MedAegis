package com.healthboot.service;

import com.healthboot.dto.AiGovernanceStatsDto;
import com.healthboot.entity.PageResult;
import com.healthboot.pojo.AiCallLog;
import com.healthboot.pojo.HealthKbChunk;
import com.healthboot.pojo.PromptTemplate;
import com.healthboot.pojo.PromptTemplateVersion;
import com.healthboot.pojo.SensitiveWord;

import java.util.List;

/**
 * AI 治理中心 V2（提示词版本化发布与回滚、敏感词、细粒度审计日志与可观测统计看板）
 */
public interface AiGovernanceService {

    PageResult listPromptTemplates(Integer page, Integer pageSize, String keyword, Integer enabled, String scene);

    void savePromptTemplate(PromptTemplate template);

    void deletePromptTemplate(Integer id);

    /**
     * 查询某模板编码的全部历史版本（按版本号降序）
     */
    List<PromptTemplateVersion> listPromptVersions(String templateCode);

    /**
     * 创建并发布（或保存草稿）模板版本；若为 ACTIVE 则保证同 code 仅有一个 ACTIVE 版本
     */
    PromptTemplateVersion publishPromptVersion(PromptTemplateVersion version);

    /**
     * 一键回滚到历史指定版本，原子切换 ACTIVE 状态并同步主表 t_prompt_template
     */
    PromptTemplateVersion rollbackPromptVersion(String templateCode, Integer targetVersion, String operator, String changeNote);

    PageResult listSensitiveWords(Integer page, Integer pageSize, String keyword, Integer enabled, String level);

    void saveSensitiveWord(SensitiveWord word);

    void deleteSensitiveWord(Integer id);

    /**
     * AI 调用审计日志
     */
    PageResult listAiCallLogs(Integer page, Integer pageSize, String scene, String templateCode, String status);

    PageResult listAiCallLogs(Integer page, Integer pageSize, String scene, String templateCode, String status, String traceId);

    AiCallLog getAiCallLogDetail(Integer id);

    /**
     * 近 N 天（如 7 / 30 天）AI 治理可观测统计看板
     */
    AiGovernanceStatsDto getGovernanceStats(Integer days);

    /**
     * RAG 医学参考知识库在线治理（分页检索、新增/更新、删除）
     */
    PageResult listKbChunks(Integer page, Integer pageSize, String keyword, String category, Integer enabled);

    HealthKbChunk saveKbChunk(HealthKbChunk chunk);

    void deleteKbChunk(Integer id);
}
