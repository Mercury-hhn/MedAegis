package com.healthboot.service;

import com.healthboot.dto.AiChatContextDto;
import com.healthboot.dto.AiFollowupScriptResponse;
import com.healthboot.dto.AiHealthChatResponse;
import com.healthboot.pojo.AiCallLog;

/**
 * AI 辅助能力（健康问答 / 随访话术生成 / V2 结构化与流式预准备）
 *
 * <p>说明：本接口仅用于体检科普与健康管理辅助，不替代专业医疗诊断或处方。</p>
 */
public interface AiAssistantService {

    /**
     * 健康问答（向后兼容旧文本签名，内部走完整双向护栏与结构化渲染）
     */
    String healthChat(String question);

    /**
     * V2 结构化健康问答（含输入护栏 + 多期趋势聚合 + RAG 知识溯源 + JSON Schema 自愈 + 输出医疗红线拦截）
     */
    AiHealthChatResponse healthChatStructured(Integer memberId, String question, Integer reportId);

    /**
     * V2 结构化健康问答（支持指定 forceLocalRule 供离线 Eval 本地规则模式与真实 API 模式对比评测）
     */
    AiHealthChatResponse healthChatStructured(Integer memberId, String question, Integer reportId, boolean forceLocalRule);

    /**
     * V3 结构化健康问答（支持多轮会话记忆 sessionId + 受控只读 Tool Calling + Hybrid RAG）
     */
    AiHealthChatResponse healthChatStructured(Integer memberId, String question, Integer reportId, String sessionId, boolean forceLocalRule);

    /**
     * 随访话术生成（向后兼容旧文本签名）
     */
    String generateFollowupScript(String memberName, String goal, String reportSummary);

    /**
     * V2 结构化随访话术生成
     */
    AiFollowupScriptResponse generateFollowupScriptStructured(String memberName, String goal, String reportSummary, Integer memberId);

    /**
     * 为 HTTP SSE 流式端点快速准备预处理上下文（毫秒级 RPC：输入护栏 + 限流检查 + 缓存查询 + 趋势聚合 + RAG Top-3 + 只读工具 + 多轮记忆）
     */
    AiChatContextDto prepareHealthChatContext(Integer memberId, String question, Integer reportId);

    AiChatContextDto prepareHealthChatContext(Integer memberId, String question, Integer reportId, String sessionId);

    /**
     * 供 HTTP SSE 流式端点异步落库细粒度审计日志与缓存回填
     */
    void recordExternalAuditLog(AiCallLog log, String cacheKey, AiHealthChatResponse cacheableResponse);
}
