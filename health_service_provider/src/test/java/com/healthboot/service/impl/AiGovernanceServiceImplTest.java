package com.healthboot.service.impl;

import com.github.pagehelper.Page;
import com.healthboot.dao.AiCallLogDao;
import com.healthboot.dao.PromptTemplateDao;
import com.healthboot.dao.PromptTemplateVersionDao;
import com.healthboot.dto.AiGovernanceStatsDto;
import com.healthboot.pojo.AiCallLog;
import com.healthboot.pojo.PromptTemplate;
import com.healthboot.pojo.PromptTemplateVersion;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Phase 3 单元测试：
 * 验证 Prompt 模板版本发布、同一 code 仅允许一个 ACTIVE 版本、一键回滚历史版本、以及治理统计看板（P50/P95/拦截率/Token）。
 */
public class AiGovernanceServiceImplTest {

    private AiGovernanceServiceImpl governanceService;
    private Map<String, PromptTemplate> mainTemplates;
    private List<PromptTemplateVersion> versions;
    private List<AiCallLog> logs;

    @Before
    public void setUp() {
        governanceService = new AiGovernanceServiceImpl();
        mainTemplates = new LinkedHashMap<>();
        versions = new ArrayList<>();
        logs = new ArrayList<>();

        governanceService.setPromptTemplateDao(new PromptTemplateDao() {
            private int seq = 1;

            @Override
            public Page<PromptTemplate> findByPage(String keyword, Integer enabled, String scene) {
                return null;
            }

            @Override
            public PromptTemplate findById(Integer id) {
                for (PromptTemplate t : mainTemplates.values()) {
                    if (id.equals(t.getId())) {
                        return t;
                    }
                }
                return null;
            }

            @Override
            public PromptTemplate findByCode(String code) {
                return mainTemplates.get(code);
            }

            @Override
            public List<PromptTemplate> findEnabledByScene(String scene) {
                return new ArrayList<>(mainTemplates.values());
            }

            @Override
            public int insert(PromptTemplate template) {
                template.setId(seq++);
                mainTemplates.put(template.getCode(), template);
                return 1;
            }

            @Override
            public int update(PromptTemplate template) {
                mainTemplates.put(template.getCode(), template);
                return 1;
            }

            @Override
            public int deleteById(Integer id) {
                return 1;
            }
        });

        governanceService.setPromptTemplateVersionDao(new PromptTemplateVersionDao() {
            private int seq = 1;

            @Override
            public List<PromptTemplateVersion> findByTemplateCode(String templateCode) {
                List<PromptTemplateVersion> out = new ArrayList<>();
                for (PromptTemplateVersion v : versions) {
                    if (templateCode.equals(v.getTemplateCode())) {
                        out.add(v);
                    }
                }
                out.sort((a, b) -> Integer.compare(b.getVersion(), a.getVersion()));
                return out;
            }

            @Override
            public PromptTemplateVersion findByCodeAndVersion(String templateCode, Integer version) {
                for (PromptTemplateVersion v : versions) {
                    if (templateCode.equals(v.getTemplateCode()) && version.equals(v.getVersion())) {
                        return v;
                    }
                }
                return null;
            }

            @Override
            public PromptTemplateVersion findActiveByCode(String templateCode) {
                for (PromptTemplateVersion v : versions) {
                    if (templateCode.equals(v.getTemplateCode()) && "ACTIVE".equals(v.getStatus())) {
                        return v;
                    }
                }
                return null;
            }

            @Override
            public Integer findMaxVersionByCode(String templateCode) {
                int max = 0;
                for (PromptTemplateVersion v : versions) {
                    if (templateCode.equals(v.getTemplateCode()) && v.getVersion() > max) {
                        max = v.getVersion();
                    }
                }
                return max;
            }

            @Override
            public int insert(PromptTemplateVersion version) {
                version.setId(seq++);
                versions.add(version);
                return 1;
            }

            @Override
            public int archiveActiveByCode(String templateCode) {
                int count = 0;
                for (PromptTemplateVersion v : versions) {
                    if (templateCode.equals(v.getTemplateCode()) && "ACTIVE".equals(v.getStatus())) {
                        v.setStatus("ARCHIVED");
                        count++;
                    }
                }
                return count;
            }

            @Override
            public int activateVersion(String templateCode, Integer version, String publishedBy, String changeNote) {
                for (PromptTemplateVersion v : versions) {
                    if (templateCode.equals(v.getTemplateCode()) && version.equals(v.getVersion())) {
                        v.setStatus("ACTIVE");
                        v.setPublishedBy(publishedBy);
                        v.setPublishedTime(new Date());
                        v.setChangeNote(changeNote);
                        return 1;
                    }
                }
                return 0;
            }
        });

        governanceService.setAiCallLogDao(new AiCallLogDao() {
            @Override
            public int insert(AiCallLog log) {
                logs.add(log);
                return 1;
            }

            @Override
            public Page<AiCallLog> findByPage(String scene, String templateCode, String status, String traceId) {
                return null;
            }

            @Override
            public AiCallLog findById(Integer id) {
                return null;
            }

            @Override
            public List<AiCallLog> findRecentLogs(Integer days) {
                return logs;
            }
        });
    }

    @Test
    public void testPromptVersioningSingleActiveAndRollback() {
        PromptTemplateVersion v1 = new PromptTemplateVersion();
        v1.setTemplateCode("AI_HEALTH_CHAT");
        v1.setName("健康问答");
        v1.setScene("HEALTH_CHAT");
        v1.setSystemTpl("v1-system");
        v1.setUserTpl("v1-user:${question}");
        v1.setStatus("ACTIVE");
        v1.setChangeNote("初版发布");
        PromptTemplateVersion savedV1 = governanceService.publishPromptVersion(v1);
        Assert.assertEquals(Integer.valueOf(1), savedV1.getVersion());

        PromptTemplateVersion v2 = new PromptTemplateVersion();
        v2.setTemplateCode("AI_HEALTH_CHAT");
        v2.setSystemTpl("v2-system");
        v2.setUserTpl("v2-user:${question}");
        v2.setStatus("ACTIVE");
        v2.setChangeNote("优化结构化约束");
        PromptTemplateVersion savedV2 = governanceService.publishPromptVersion(v2);
        Assert.assertEquals(Integer.valueOf(2), savedV2.getVersion());

        // 同一 code 只能有一个 ACTIVE，且当前主表同步为 v2
        Assert.assertEquals(1, countActive("AI_HEALTH_CHAT"));
        Assert.assertEquals("v2-system", mainTemplates.get("AI_HEALTH_CHAT").getSystemTpl());
        Assert.assertEquals(Integer.valueOf(2), mainTemplates.get("AI_HEALTH_CHAT").getCurrentVersion());

        // 一键回滚至 v1
        PromptTemplateVersion rolled = governanceService.rollbackPromptVersion("AI_HEALTH_CHAT", 1, "tester", "v2 效果回退");
        Assert.assertEquals(Integer.valueOf(1), rolled.getVersion());
        Assert.assertEquals("ACTIVE", rolled.getStatus());
        Assert.assertEquals(1, countActive("AI_HEALTH_CHAT"));
        Assert.assertEquals("v1-system", mainTemplates.get("AI_HEALTH_CHAT").getSystemTpl());
        Assert.assertEquals(Integer.valueOf(1), mainTemplates.get("AI_HEALTH_CHAT").getCurrentVersion());
    }

    @Test
    public void testGovernanceStatsAggregation() {
        logs.add(makeLog("SUCCESS", "PASS", 100, 120, 80, 0, 1, 2, "deepseek-primary"));
        logs.add(makeLog("SUCCESS", "INPUT_MASKED", 200, 100, 60, 0, 1, 1, "deepseek-primary"));
        logs.add(makeLog("BLOCKED", "INPUT_BLOCKED", 10, 0, 0, 0, 1, 0, "guardrail-input"));
        logs.add(makeLog("BLOCKED", "OUTPUT_BLOCKED", 400, 150, 90, 0, 1, 1, "deepseek-primary"));
        logs.add(makeLog("SUCCESS", "PASS", 800, 0, 0, 1, 1, 3, "local-rule-engine"));

        AiGovernanceStatsDto stats = governanceService.getGovernanceStats(7);
        Assert.assertEquals(5L, stats.getTotalCalls());
        Assert.assertEquals(3L, stats.getSuccessCalls());
        Assert.assertEquals(2L, stats.getBlockedCalls());
        Assert.assertEquals(40.0, stats.getGuardrailInterceptRate(), 0.01);
        Assert.assertEquals(20.0, stats.getFallbackRate(), 0.01);
        Assert.assertEquals(100.0, stats.getSchemaValidRate(), 0.01);
        Assert.assertEquals(200, stats.getP50LatencyMs());
        Assert.assertEquals(800, stats.getP95LatencyMs());
        Assert.assertEquals(600L, stats.getTotalTokens());
    }

    private int countActive(String code) {
        int cnt = 0;
        for (PromptTemplateVersion v : versions) {
            if (code.equals(v.getTemplateCode()) && "ACTIVE".equals(v.getStatus())) {
                cnt++;
            }
        }
        return cnt;
    }

    private AiCallLog makeLog(String status, String guardrail, int latency, int pt, int ct, int fallback, int schemaValid, int citations, String provider) {
        AiCallLog l = new AiCallLog();
        l.setStatus(status);
        l.setGuardrailAction(guardrail);
        l.setLatencyMs(latency);
        l.setDurationMs(latency);
        l.setPromptTokens(pt);
        l.setCompletionTokens(ct);
        l.setFallbackUsed(fallback);
        l.setSchemaValid(schemaValid);
        l.setCitationCount(citations);
        l.setProviderName(provider);
        l.setCreatedTime(new Date());
        return l;
    }
}
