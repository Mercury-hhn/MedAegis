package com.healthboot.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.healthboot.ai.AiTokenBudgetGuard;
import com.healthboot.ai.LlmProviderRouter;
import com.healthboot.dao.AiCallLogDao;
import com.healthboot.dao.HealthKbChunkDao;
import com.healthboot.dao.PromptTemplateDao;
import com.healthboot.dao.PromptTemplateVersionDao;
import com.healthboot.dao.SensitiveWordDao;
import com.healthboot.dto.AiGovernanceStatsDto;
import com.healthboot.entity.PageResult;
import com.healthboot.pojo.AiCallLog;
import com.healthboot.pojo.HealthKbChunk;
import com.healthboot.pojo.PromptTemplate;
import com.healthboot.pojo.PromptTemplateVersion;
import com.healthboot.pojo.SensitiveWord;
import com.healthboot.service.AiGovernanceService;
import org.apache.dubbo.config.annotation.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import redis.clients.jedis.JedisPool;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service(interfaceClass = AiGovernanceService.class)
@Transactional
public class AiGovernanceServiceImpl implements AiGovernanceService {

    public static final String STATUS_DRAFT = "DRAFT";
    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_ARCHIVED = "ARCHIVED";

    @Autowired(required = false)
    private PromptTemplateDao promptTemplateDao;

    @Autowired(required = false)
    private PromptTemplateVersionDao promptTemplateVersionDao;

    @Autowired(required = false)
    private SensitiveWordDao sensitiveWordDao;

    @Autowired(required = false)
    private AiCallLogDao aiCallLogDao;

    @Autowired(required = false)
    private HealthKbChunkDao healthKbChunkDao;

    @Autowired(required = false)
    private JedisPool jedisPool;

    public void setHealthKbChunkDao(HealthKbChunkDao healthKbChunkDao) {
        this.healthKbChunkDao = healthKbChunkDao;
    }

    public void setJedisPool(JedisPool jedisPool) {
        this.jedisPool = jedisPool;
    }

    public void setPromptTemplateDao(PromptTemplateDao promptTemplateDao) {
        this.promptTemplateDao = promptTemplateDao;
    }

    public void setPromptTemplateVersionDao(PromptTemplateVersionDao promptTemplateVersionDao) {
        this.promptTemplateVersionDao = promptTemplateVersionDao;
    }

    public void setSensitiveWordDao(SensitiveWordDao sensitiveWordDao) {
        this.sensitiveWordDao = sensitiveWordDao;
    }

    public void setAiCallLogDao(AiCallLogDao aiCallLogDao) {
        this.aiCallLogDao = aiCallLogDao;
    }

    @Override
    public PageResult listPromptTemplates(Integer page, Integer pageSize, String keyword, Integer enabled, String scene) {
        if (promptTemplateDao == null) {
            return new PageResult(0L, Collections.emptyList());
        }
        int currentPage = page == null || page < 1 ? 1 : page;
        int size = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100);
        PageHelper.startPage(currentPage, size);
        Page<PromptTemplate> pageData = promptTemplateDao.findByPage(trim(keyword), enabled, trim(scene));
        List rows = pageData == null ? Collections.emptyList() : pageData.getResult();
        long total = pageData == null ? 0L : pageData.getTotal();
        return new PageResult(total, rows);
    }

    @Override
    public void savePromptTemplate(PromptTemplate template) {
        if (promptTemplateDao == null) {
            throw new IllegalStateException("promptTemplateDao not configured");
        }
        if (template == null) {
            throw new IllegalArgumentException("template不能为空");
        }
        String code = trim(template.getCode());
        if (!StringUtils.hasText(code)) {
            throw new IllegalArgumentException("code不能为空");
        }
        template.setCode(code);
        template.setName(StringUtils.hasText(template.getName()) ? template.getName().trim() : code);
        template.setScene(StringUtils.hasText(template.getScene()) ? template.getScene().trim() : "AI");
        template.setSystemTpl(template.getSystemTpl() == null ? "" : template.getSystemTpl().trim());
        template.setUserTpl(template.getUserTpl() == null ? "" : template.getUserTpl().trim());
        template.setEnabled(template.getEnabled() == null ? 1 : (template.getEnabled() == 0 ? 0 : 1));

        if (template.getSystemTpl().isEmpty() || template.getUserTpl().isEmpty()) {
            throw new IllegalArgumentException("systemTpl/userTpl不能为空");
        }

        PromptTemplate exists = promptTemplateDao.findByCode(code);
        if (exists != null && (template.getId() == null || !exists.getId().equals(template.getId()))) {
            throw new IllegalArgumentException("code已存在：" + code);
        }

        String targetStatus = normalizeStatus(template.getStatus(), template.getEnabled());
        String publisher = StringUtils.hasText(template.getPublishedBy()) ? template.getPublishedBy().trim() : "admin";
        String note = StringUtils.hasText(template.getChangeNote()) ? template.getChangeNote().trim() : "后台保存更新";

        int nextVersion = 1;
        if (promptTemplateVersionDao != null) {
            Integer maxVer = promptTemplateVersionDao.findMaxVersionByCode(code);
            nextVersion = (maxVer == null ? 0 : maxVer) + 1;
        } else if (exists != null && exists.getCurrentVersion() != null) {
            nextVersion = exists.getCurrentVersion() + 1;
        }

        template.setCurrentVersion(nextVersion);
        template.setStatus(targetStatus);
        template.setPublishedBy(publisher);
        template.setPublishedTime(new Date());
        template.setChangeNote(note);

        if (template.getId() == null) {
            promptTemplateDao.insert(template);
        } else {
            int updated = promptTemplateDao.update(template);
            if (updated <= 0) {
                throw new IllegalArgumentException("模板不存在或已删除");
            }
        }

        if (promptTemplateVersionDao != null) {
            if (STATUS_ACTIVE.equals(targetStatus)) {
                promptTemplateVersionDao.archiveActiveByCode(code);
            }
            PromptTemplateVersion ver = new PromptTemplateVersion();
            ver.setTemplateCode(code);
            ver.setVersion(nextVersion);
            ver.setName(template.getName());
            ver.setScene(template.getScene());
            ver.setSystemTpl(template.getSystemTpl());
            ver.setUserTpl(template.getUserTpl());
            ver.setStatus(targetStatus);
            ver.setChangeNote(note);
            ver.setPublishedBy(publisher);
            ver.setPublishedTime(STATUS_ACTIVE.equals(targetStatus) ? new Date() : null);
            promptTemplateVersionDao.insert(ver);
        }
    }

    @Override
    public void deletePromptTemplate(Integer id) {
        if (promptTemplateDao == null) {
            throw new IllegalStateException("promptTemplateDao not configured");
        }
        if (id == null) {
            throw new IllegalArgumentException("id不能为空");
        }
        promptTemplateDao.deleteById(id);
    }

    @Override
    public List<PromptTemplateVersion> listPromptVersions(String templateCode) {
        if (promptTemplateVersionDao == null || !StringUtils.hasText(templateCode)) {
            return Collections.emptyList();
        }
        List<PromptTemplateVersion> list = promptTemplateVersionDao.findByTemplateCode(templateCode.trim());
        return list == null ? Collections.<PromptTemplateVersion>emptyList() : list;
    }

    @Override
    public PromptTemplateVersion publishPromptVersion(PromptTemplateVersion version) {
        if (promptTemplateVersionDao == null || promptTemplateDao == null) {
            throw new IllegalStateException("promptTemplateVersionDao not configured");
        }
        if (version == null || !StringUtils.hasText(version.getTemplateCode())) {
            throw new IllegalArgumentException("templateCode不能为空");
        }
        String code = version.getTemplateCode().trim();
        String systemTpl = version.getSystemTpl() == null ? "" : version.getSystemTpl().trim();
        String userTpl = version.getUserTpl() == null ? "" : version.getUserTpl().trim();
        if (systemTpl.isEmpty() || userTpl.isEmpty()) {
            throw new IllegalArgumentException("systemTpl/userTpl不能为空");
        }

        String status = normalizeStatus(version.getStatus(), 1);
        String publisher = StringUtils.hasText(version.getPublishedBy()) ? version.getPublishedBy().trim() : "admin";
        String changeNote = StringUtils.hasText(version.getChangeNote()) ? version.getChangeNote().trim() : "发布新版本";

        Integer maxVer = promptTemplateVersionDao.findMaxVersionByCode(code);
        int nextVer = (maxVer == null ? 0 : maxVer) + 1;

        PromptTemplate existingMain = promptTemplateDao.findByCode(code);
        String name = StringUtils.hasText(version.getName())
                ? version.getName().trim()
                : (existingMain != null ? existingMain.getName() : code);
        String scene = StringUtils.hasText(version.getScene())
                ? version.getScene().trim()
                : (existingMain != null ? existingMain.getScene() : "AI");

        if (STATUS_ACTIVE.equals(status)) {
            promptTemplateVersionDao.archiveActiveByCode(code);
        }

        PromptTemplateVersion toInsert = new PromptTemplateVersion();
        toInsert.setTemplateCode(code);
        toInsert.setVersion(nextVer);
        toInsert.setName(name);
        toInsert.setScene(scene);
        toInsert.setSystemTpl(systemTpl);
        toInsert.setUserTpl(userTpl);
        toInsert.setStatus(status);
        toInsert.setChangeNote(changeNote);
        toInsert.setPublishedBy(publisher);
        toInsert.setPublishedTime(STATUS_ACTIVE.equals(status) ? new Date() : null);
        promptTemplateVersionDao.insert(toInsert);

        if (STATUS_ACTIVE.equals(status)) {
            syncMainTemplateFromVersion(existingMain, toInsert);
        }
        return toInsert;
    }

    @Override
    public PromptTemplateVersion rollbackPromptVersion(String templateCode, Integer targetVersion, String operator, String changeNote) {
        if (promptTemplateVersionDao == null || promptTemplateDao == null) {
            throw new IllegalStateException("promptTemplateVersionDao not configured");
        }
        if (!StringUtils.hasText(templateCode) || targetVersion == null || targetVersion < 1) {
            throw new IllegalArgumentException("templateCode 与 targetVersion 不能为空");
        }
        String code = templateCode.trim();
        PromptTemplateVersion target = promptTemplateVersionDao.findByCodeAndVersion(code, targetVersion);
        if (target == null) {
            throw new IllegalArgumentException("目标历史版本不存在：" + code + " v" + targetVersion);
        }

        String op = StringUtils.hasText(operator) ? operator.trim() : "admin";
        String note = StringUtils.hasText(changeNote) ? changeNote.trim() : ("回滚激活至 v" + targetVersion);

        // 同一 code 仅允许一个 ACTIVE 版本：先归档当前 ACTIVE，再激活目标历史版本
        promptTemplateVersionDao.archiveActiveByCode(code);
        promptTemplateVersionDao.activateVersion(code, targetVersion, op, note);

        PromptTemplateVersion activated = promptTemplateVersionDao.findByCodeAndVersion(code, targetVersion);
        if (activated == null) {
            activated = target;
            activated.setStatus(STATUS_ACTIVE);
            activated.setPublishedBy(op);
            activated.setPublishedTime(new Date());
            activated.setChangeNote(note);
        }

        PromptTemplate existingMain = promptTemplateDao.findByCode(code);
        syncMainTemplateFromVersion(existingMain, activated);
        return activated;
    }

    private void syncMainTemplateFromVersion(PromptTemplate existingMain, PromptTemplateVersion activeVersion) {
        if (existingMain == null) {
            PromptTemplate created = new PromptTemplate();
            created.setCode(activeVersion.getTemplateCode());
            created.setName(activeVersion.getName());
            created.setScene(activeVersion.getScene());
            created.setSystemTpl(activeVersion.getSystemTpl());
            created.setUserTpl(activeVersion.getUserTpl());
            created.setEnabled(1);
            created.setCurrentVersion(activeVersion.getVersion());
            created.setStatus(STATUS_ACTIVE);
            created.setChangeNote(activeVersion.getChangeNote());
            created.setPublishedBy(activeVersion.getPublishedBy());
            created.setPublishedTime(activeVersion.getPublishedTime() == null ? new Date() : activeVersion.getPublishedTime());
            promptTemplateDao.insert(created);
        } else {
            existingMain.setName(activeVersion.getName());
            existingMain.setScene(activeVersion.getScene());
            existingMain.setSystemTpl(activeVersion.getSystemTpl());
            existingMain.setUserTpl(activeVersion.getUserTpl());
            existingMain.setEnabled(1);
            existingMain.setCurrentVersion(activeVersion.getVersion());
            existingMain.setStatus(STATUS_ACTIVE);
            existingMain.setChangeNote(activeVersion.getChangeNote());
            existingMain.setPublishedBy(activeVersion.getPublishedBy());
            existingMain.setPublishedTime(activeVersion.getPublishedTime() == null ? new Date() : activeVersion.getPublishedTime());
            promptTemplateDao.update(existingMain);
        }
    }

    @Override
    public PageResult listSensitiveWords(Integer page, Integer pageSize, String keyword, Integer enabled, String level) {
        if (sensitiveWordDao == null) {
            return new PageResult(0L, Collections.emptyList());
        }
        int currentPage = page == null || page < 1 ? 1 : page;
        int size = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100);
        PageHelper.startPage(currentPage, size);
        Page<SensitiveWord> pageData = sensitiveWordDao.findByPage(trim(keyword), enabled, trim(level));
        List rows = pageData == null ? Collections.emptyList() : pageData.getResult();
        long total = pageData == null ? 0L : pageData.getTotal();
        return new PageResult(total, rows);
    }

    @Override
    public void saveSensitiveWord(SensitiveWord word) {
        if (sensitiveWordDao == null) {
            throw new IllegalStateException("sensitiveWordDao not configured");
        }
        if (word == null) {
            throw new IllegalArgumentException("word不能为空");
        }
        String w = trim(word.getWord());
        if (!StringUtils.hasText(w)) {
            throw new IllegalArgumentException("敏感词不能为空");
        }
        word.setWord(w);
        word.setLevel(StringUtils.hasText(word.getLevel()) ? word.getLevel().trim() : "BLOCK");
        word.setEnabled(word.getEnabled() == null ? 1 : (word.getEnabled() == 0 ? 0 : 1));

        SensitiveWord exists = sensitiveWordDao.findByWord(w);
        if (exists != null && (word.getId() == null || !exists.getId().equals(word.getId()))) {
            throw new IllegalArgumentException("敏感词已存在：" + w);
        }

        if (word.getId() == null) {
            sensitiveWordDao.insert(word);
        } else {
            int updated = sensitiveWordDao.update(word);
            if (updated <= 0) {
                throw new IllegalArgumentException("敏感词不存在或已删除");
            }
        }
    }

    @Override
    public void deleteSensitiveWord(Integer id) {
        if (sensitiveWordDao == null) {
            throw new IllegalStateException("sensitiveWordDao not configured");
        }
        if (id == null) {
            throw new IllegalArgumentException("id不能为空");
        }
        sensitiveWordDao.deleteById(id);
    }

    @Override
    public PageResult listAiCallLogs(Integer page, Integer pageSize, String scene, String templateCode, String status) {
        return listAiCallLogs(page, pageSize, scene, templateCode, status, null);
    }

    @Override
    public PageResult listAiCallLogs(Integer page, Integer pageSize, String scene, String templateCode, String status, String traceId) {
        if (aiCallLogDao == null) {
            return new PageResult(0L, Collections.emptyList());
        }
        int currentPage = page == null || page < 1 ? 1 : page;
        int size = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100);
        PageHelper.startPage(currentPage, size);
        Page<AiCallLog> pageData = aiCallLogDao.findByPage(trim(scene), trim(templateCode), trim(status), trim(traceId));
        List rows = pageData == null ? Collections.emptyList() : pageData.getResult();
        long total = pageData == null ? 0L : pageData.getTotal();
        return new PageResult(total, rows);
    }

    @Override
    public AiCallLog getAiCallLogDetail(Integer id) {
        if (aiCallLogDao == null) {
            return null;
        }
        if (id == null) {
            throw new IllegalArgumentException("id不能为空");
        }
        return aiCallLogDao.findById(id);
    }

    @Override
    public AiGovernanceStatsDto getGovernanceStats(Integer days) {
        int windowDays = (days == null || days <= 0) ? 7 : Math.min(days, 90);
        AiGovernanceStatsDto dto = new AiGovernanceStatsDto();
        dto.setDays(windowDays);
        dto.setDailyBudget(new AiTokenBudgetGuard(jedisPool).getDailySnapshot());
        dto.setCircuitBreakers(LlmProviderRouter.snapshotGlobalCircuitBreakers());

        if (aiCallLogDao == null) {
            return dto;
        }
        List<AiCallLog> logs = aiCallLogDao.findRecentLogs(windowDays);
        if (logs == null || logs.isEmpty()) {
            return dto;
        }

        long total = logs.size();
        long success = 0;
        long failed = 0;
        long blocked = 0;
        long inputBlocked = 0;
        long inputMasked = 0;
        long outputBlocked = 0;
        long passCount = 0;
        long fallbackCount = 0;
        long schemaValidCount = 0;
        long totalPromptTokens = 0;
        long totalCompletionTokens = 0;
        long totalCitations = 0;
        long latencySum = 0;

        List<Integer> latencies = new ArrayList<>(logs.size());
        Map<String, Long> guardrailDist = new LinkedHashMap<>();
        Map<String, Long> providerDist = new LinkedHashMap<>();
        Map<String, DailyBucket> dailyMap = new LinkedHashMap<>();
        SimpleDateFormat dayFmt = new SimpleDateFormat("yyyy-MM-dd");

        for (AiCallLog log : logs) {
            if (log == null) {
                continue;
            }
            String st = log.getStatus() == null ? "SUCCESS" : log.getStatus().trim().toUpperCase(Locale.ROOT);
            if ("SUCCESS".equals(st)) {
                success++;
            } else if ("FAILED".equals(st)) {
                failed++;
            } else if ("BLOCKED".equals(st)) {
                blocked++;
            }

            String action = resolveGuardrailAction(log);
            guardrailDist.put(action, (guardrailDist.containsKey(action) ? guardrailDist.get(action) : 0L) + 1L);
            if ("INPUT_BLOCKED".equals(action)) {
                inputBlocked++;
            } else if ("INPUT_MASKED".equals(action)) {
                inputMasked++;
            } else if ("OUTPUT_BLOCKED".equals(action)) {
                outputBlocked++;
            } else if ("PASS".equals(action)) {
                passCount++;
            }

            if (log.getFallbackUsed() != null && log.getFallbackUsed() == 1) {
                fallbackCount++;
            }
            if (log.getSchemaValid() == null || log.getSchemaValid() == 1) {
                schemaValidCount++;
            }

            int lat = log.getLatencyMs() != null && log.getLatencyMs() > 0
                    ? log.getLatencyMs()
                    : (log.getDurationMs() == null ? 0 : Math.max(0, log.getDurationMs()));
            latencies.add(lat);
            latencySum += lat;

            totalPromptTokens += log.getPromptTokens() == null ? 0 : Math.max(0, log.getPromptTokens());
            totalCompletionTokens += log.getCompletionTokens() == null ? 0 : Math.max(0, log.getCompletionTokens());
            totalCitations += log.getCitationCount() == null ? 0 : Math.max(0, log.getCitationCount());

            String provider = StringUtils.hasText(log.getProviderName()) ? log.getProviderName().trim() : "unknown";
            providerDist.put(provider, (providerDist.containsKey(provider) ? providerDist.get(provider) : 0L) + 1L);

            String dayKey = log.getCreatedTime() == null ? "unknown" : dayFmt.format(log.getCreatedTime());
            DailyBucket bucket = dailyMap.get(dayKey);
            if (bucket == null) {
                bucket = new DailyBucket(dayKey);
                dailyMap.put(dayKey, bucket);
            }
            bucket.total++;
            if ("SUCCESS".equals(st)) {
                bucket.success++;
            }
            if ("BLOCKED".equals(st) || "INPUT_BLOCKED".equals(action) || "OUTPUT_BLOCKED".equals(action)) {
                bucket.blocked++;
            }
            if (log.getFallbackUsed() != null && log.getFallbackUsed() == 1) {
                bucket.fallback++;
            }
        }

        Collections.sort(latencies);
        dto.setTotalCalls(total);
        dto.setSuccessCalls(success);
        dto.setFailedCalls(failed);
        dto.setBlockedCalls(blocked);
        dto.setSuccessRate(roundPct(success, total));
        dto.setInputBlockedCount(inputBlocked);
        dto.setInputMaskedCount(inputMasked);
        dto.setOutputBlockedCount(outputBlocked);
        dto.setPassCount(passCount);
        dto.setGuardrailInterceptRate(roundPct(inputBlocked + outputBlocked, total));
        dto.setFallbackCount(fallbackCount);
        dto.setFallbackRate(roundPct(fallbackCount, total));
        dto.setSchemaValidCount(schemaValidCount);
        dto.setSchemaValidRate(roundPct(schemaValidCount, total));
        dto.setP50LatencyMs(percentile(latencies, 0.50));
        dto.setP95LatencyMs(percentile(latencies, 0.95));
        dto.setAvgLatencyMs((int) Math.round((double) latencySum / total));
        dto.setTotalPromptTokens(totalPromptTokens);
        dto.setTotalCompletionTokens(totalCompletionTokens);
        dto.setTotalTokens(totalPromptTokens + totalCompletionTokens);
        dto.setAvgCitationCount(Math.round(((double) totalCitations / total) * 100.0) / 100.0);
        dto.setGuardrailDistribution(guardrailDist);
        dto.setProviderDistribution(providerDist);

        List<Map<String, Object>> trendList = new ArrayList<>();
        for (DailyBucket b : dailyMap.values()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("date", b.date);
            row.put("total", b.total);
            row.put("success", b.success);
            row.put("blocked", b.blocked);
            row.put("fallback", b.fallback);
            trendList.add(row);
        }
        dto.setDailyTrend(trendList);
        return dto;
    }

    @Override
    public PageResult listKbChunks(Integer page, Integer pageSize, String keyword, String category, Integer enabled) {
        if (healthKbChunkDao == null) {
            return new PageResult(0L, Collections.emptyList());
        }
        int currentPage = page == null || page < 1 ? 1 : page;
        int size = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100);
        PageHelper.startPage(currentPage, size);
        Page<HealthKbChunk> pageData = healthKbChunkDao.findByPage(trim(keyword), trim(category), enabled);
        List rows = pageData == null ? Collections.emptyList() : pageData.getResult();
        long total = pageData == null ? 0L : pageData.getTotal();
        return new PageResult(total, rows);
    }

    @Override
    public HealthKbChunk saveKbChunk(HealthKbChunk chunk) {
        if (healthKbChunkDao == null) {
            throw new IllegalStateException("healthKbChunkDao not configured");
        }
        if (chunk == null) {
            throw new IllegalArgumentException("chunk不能为空");
        }
        String docCode = trim(chunk.getDocCode());
        String title = trim(chunk.getTitle());
        String content = trim(chunk.getContent());
        if (!StringUtils.hasText(docCode) || !StringUtils.hasText(title) || !StringUtils.hasText(content)) {
            throw new IllegalArgumentException("docCode / title / content 不能为空");
        }
        chunk.setDocCode(docCode);
        chunk.setTitle(title);
        chunk.setCategory(StringUtils.hasText(chunk.getCategory()) ? chunk.getCategory().trim() : "通用科普");
        chunk.setIndicatorTags(chunk.getIndicatorTags() == null ? "" : chunk.getIndicatorTags().trim());
        chunk.setContent(content);
        chunk.setSourceName(StringUtils.hasText(chunk.getSourceName()) ? chunk.getSourceName().trim() : "《临床体检科普参考库》");
        chunk.setEnabled(chunk.getEnabled() == null ? 1 : (chunk.getEnabled() == 0 ? 0 : 1));

        HealthKbChunk existing = healthKbChunkDao.findByDocCode(docCode);
        if (existing != null && (chunk.getId() == null || !existing.getId().equals(chunk.getId()))) {
            throw new IllegalArgumentException("docCode已存在：" + docCode);
        }
        if (chunk.getId() == null) {
            healthKbChunkDao.insert(chunk);
        } else {
            int updated = healthKbChunkDao.update(chunk);
            if (updated <= 0) {
                throw new IllegalArgumentException("知识库切片不存在或已删除");
            }
        }
        return chunk;
    }

    @Override
    public void deleteKbChunk(Integer id) {
        if (healthKbChunkDao == null) {
            throw new IllegalStateException("healthKbChunkDao not configured");
        }
        if (id == null) {
            throw new IllegalArgumentException("id不能为空");
        }
        healthKbChunkDao.deleteById(id);
    }

    private String resolveGuardrailAction(AiCallLog log) {
        if (StringUtils.hasText(log.getGuardrailAction())) {
            return log.getGuardrailAction().trim().toUpperCase(Locale.ROOT);
        }
        if (log.getBlocked() != null && log.getBlocked() == 1) {
            return "INPUT_BLOCKED";
        }
        if (log.getMasked() != null && log.getMasked() == 1) {
            return "INPUT_MASKED";
        }
        return "PASS";
    }

    private double roundPct(long part, long total) {
        if (total <= 0) {
            return 0.0;
        }
        return Math.round((part * 10000.0) / total) / 100.0;
    }

    private int percentile(List<Integer> sorted, double p) {
        if (sorted == null || sorted.isEmpty()) {
            return 0;
        }
        int idx = (int) Math.ceil(p * sorted.size()) - 1;
        idx = Math.max(0, Math.min(idx, sorted.size() - 1));
        return sorted.get(idx);
    }

    private String normalizeStatus(String status, Integer enabled) {
        if (StringUtils.hasText(status)) {
            String up = status.trim().toUpperCase(Locale.ROOT);
            if (STATUS_DRAFT.equals(up) || STATUS_ACTIVE.equals(up) || STATUS_ARCHIVED.equals(up)) {
                return up;
            }
        }
        return (enabled != null && enabled == 0) ? STATUS_ARCHIVED : STATUS_ACTIVE;
    }

    private String trim(String s) {
        if (!StringUtils.hasText(s)) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private static final class DailyBucket {
        final String date;
        long total;
        long success;
        long blocked;
        long fallback;

        DailyBucket(String date) {
            this.date = date;
        }
    }
}
