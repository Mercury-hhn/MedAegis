package com.healthboot.service.impl;

import com.healthboot.ai.KbRankerAndCitationVerifier;
import com.healthboot.dao.HealthKbChunkDao;
import com.healthboot.dto.AiCitationDto;
import com.healthboot.dto.IndicatorTrendItemDto;
import com.healthboot.pojo.HealthKbChunk;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 医学检验参考知识库检索与防幻觉引用校验服务（HealthKbRetrievalService）
 */
@Service
public class HealthKbRetrievalService {

    private static final int DEFAULT_TOP_K = 3;

    private final KbRankerAndCitationVerifier ranker = new KbRankerAndCitationVerifier();

    @Autowired(required = false)
    private HealthKbChunkDao healthKbChunkDao;

    public HealthKbRetrievalService() {
    }

    public HealthKbRetrievalService(HealthKbChunkDao healthKbChunkDao) {
        this.healthKbChunkDao = healthKbChunkDao;
    }

    public List<HealthKbChunk> retrieveTopK(String query, List<IndicatorTrendItemDto> trends, int topK) {
        if (healthKbChunkDao == null) {
            return Collections.emptyList();
        }
        List<HealthKbChunk> corpus;
        try {
            corpus = healthKbChunkDao.findAllEnabled();
        } catch (Exception ignored) {
            return Collections.emptyList();
        }
        return retrieveFromCorpus(query, extractIndicatorHints(trends), corpus, topK <= 0 ? DEFAULT_TOP_K : topK);
    }

    public List<HealthKbChunk> retrieveFromCorpus(String query,
                                                  Collection<String> indicatorHints,
                                                  List<HealthKbChunk> corpus,
                                                  int topK) {
        return ranker.retrieveTopK(query, indicatorHints, corpus, topK <= 0 ? DEFAULT_TOP_K : topK);
    }

    public List<AiCitationDto> verifyCitations(List<AiCitationDto> modelCitations,
                                               List<HealthKbChunk> recalledChunks) {
        return ranker.verifyAndFilterCitations(modelCitations, recalledChunks);
    }

    public List<AiCitationDto> toCitations(List<HealthKbChunk> recalledChunks) {
        return ranker.toCitations(recalledChunks);
    }

    public String formatPromptContext(List<HealthKbChunk> recalledChunks) {
        return ranker.formatPromptContext(recalledChunks);
    }

    private Set<String> extractIndicatorHints(List<IndicatorTrendItemDto> trends) {
        if (trends == null || trends.isEmpty()) {
            return Collections.emptySet();
        }
        Set<String> hints = new LinkedHashSet<>();
        for (IndicatorTrendItemDto t : trends) {
            if (t == null) {
                continue;
            }
            // 优先使用异常指标作为精准检索提示
            if (!IndicatorTrendItemDto.STATUS_NORMAL.equals(t.getStatus())) {
                if (t.getIndicatorCode() != null) {
                    hints.add(t.getIndicatorCode());
                }
                if (t.getIndicatorName() != null) {
                    hints.add(t.getIndicatorName());
                }
            }
        }
        if (hints.isEmpty()) {
            for (IndicatorTrendItemDto t : trends) {
                if (t != null && t.getIndicatorCode() != null) {
                    hints.add(t.getIndicatorCode());
                }
            }
        }
        return hints;
    }
}
