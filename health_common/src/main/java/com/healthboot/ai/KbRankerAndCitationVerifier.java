package com.healthboot.ai;

import com.healthboot.dto.AiCitationDto;
import com.healthboot.pojo.HealthKbChunk;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 轻量医学知识库检索引擎（指标标签精确匹配 + BM25 词项打分）与防幻觉引用二次校验器。
 */
public class KbRankerAndCitationVerifier {

    private static final double BM25_K1 = 1.5;
    private static final double BM25_B = 0.75;
    private static final Pattern ASCII_TOKEN_PATTERN = Pattern.compile("[a-zA-Z0-9_\\-]{2,}");
    private final HybridVectorRetriever hybridVectorRetriever = new HybridVectorRetriever();

    /**
     * Hybrid RAG 检索：指标标签精确加权 + BM25 词项召回 + 语义向量召回，采用 RRF（Reciprocal Rank Fusion）融合排序。
     */
    public List<HealthKbChunk> retrieveTopK(String query,
                                            Collection<String> indicatorHints,
                                            List<HealthKbChunk> corpus,
                                            int topK) {
        if (corpus == null || corpus.isEmpty() || topK <= 0) {
            return Collections.emptyList();
        }
        List<HealthKbChunk> active = new ArrayList<>();
        for (HealthKbChunk c : corpus) {
            if (c != null && (c.getEnabled() == null || c.getEnabled() == 1)) {
                active.add(c);
            }
        }
        if (active.isEmpty()) {
            return Collections.emptyList();
        }

        Set<String> normalizedIndicators = new LinkedHashSet<>();
        if (indicatorHints != null) {
            for (String hint : indicatorHints) {
                if (hint != null && !hint.trim().isEmpty()) {
                    normalizedIndicators.add(hint.trim().toUpperCase(Locale.ROOT));
                }
            }
        }

        String q = query == null ? "" : query.trim();
        String expandedQuery = hybridVectorRetriever.expandColloquialQuery(q);
        Set<String> queryTerms = tokenize(expandedQuery);
        for (String ind : normalizedIndicators) {
            queryTerms.addAll(tokenize(ind));
        }

        // 统计文档频率 DF 和平均文档长度 avgdl
        int docCount = active.size();
        Map<String, Integer> dfMap = new HashMap<>();
        List<Map<String, Integer>> docTfList = new ArrayList<>(docCount);
        int[] docLengths = new int[docCount];
        double totalDocLen = 0.0;

        for (int i = 0; i < docCount; i++) {
            HealthKbChunk chunk = active.get(i);
            String docText = safe(chunk.getTitle()) + " " + safe(chunk.getCategory()) + " "
                    + safe(chunk.getIndicatorTags()) + " " + safe(chunk.getContent());
            Map<String, Integer> tf = termFrequency(docText);
            docTfList.add(tf);
            int dl = 0;
            for (Integer count : tf.values()) {
                dl += count;
            }
            docLengths[i] = Math.max(1, dl);
            totalDocLen += docLengths[i];

            for (String term : tf.keySet()) {
                Integer df = dfMap.get(term);
                dfMap.put(term, df == null ? 1 : df + 1);
            }
        }
        double avgdl = totalDocLen / Math.max(1, docCount);

        List<ScoredChunk> scored = new ArrayList<>(docCount);
        String upperQuery = q.toUpperCase(Locale.ROOT);

        for (int i = 0; i < docCount; i++) {
            HealthKbChunk chunk = active.get(i);
            double score = 0.0;

            // 1. 指标标签精确匹配加权
            Set<String> tags = parseTags(chunk.getIndicatorTags());
            for (String tag : tags) {
                if (normalizedIndicators.contains(tag)) {
                    score += 8.0;
                } else if (!upperQuery.isEmpty() && tag.length() >= 2 && upperQuery.contains(tag)) {
                    score += 5.5;
                }
            }

            // 2. BM25 文本相似度
            Map<String, Integer> tfMap = docTfList.get(i);
            int dl = docLengths[i];
            for (String term : queryTerms) {
                Integer tfObj = tfMap.get(term);
                if (tfObj == null || tfObj <= 0) {
                    continue;
                }
                int df = dfMap.containsKey(term) ? dfMap.get(term) : 1;
                double idf = Math.log(1.0 + (docCount - df + 0.5) / (df + 0.5));
                double tf = tfObj.doubleValue();
                double bm25 = idf * (tf * (BM25_K1 + 1.0)) / (tf + BM25_K1 * (1.0 - BM25_B + BM25_B * dl / avgdl));
                score += bm25;
            }

            // 3. 标题直接子串命中奖励
            String titleUpper = safe(chunk.getTitle()).toUpperCase(Locale.ROOT);
            for (String ind : normalizedIndicators) {
                if (ind.length() >= 2 && titleUpper.contains(ind)) {
                    score += 3.0;
                }
            }

            if (score > 0.0) {
                scored.add(new ScoredChunk(chunk, score));
            }
        }

        Collections.sort(scored, new Comparator<ScoredChunk>() {
            @Override
            public int compare(ScoredChunk a, ScoredChunk b) {
                int cmp = Double.compare(b.score, a.score);
                if (cmp != 0) {
                    return cmp;
                }
                int idA = a.chunk.getId() == null ? 0 : a.chunk.getId();
                int idB = b.chunk.getId() == null ? 0 : b.chunk.getId();
                return Integer.compare(idA, idB);
            }
        });

        List<HealthKbChunk> bm25Candidates = new ArrayList<>();
        int poolLimit = Math.min(Math.max(topK * 3, 8), scored.size());
        for (int i = 0; i < poolLimit; i++) {
            bm25Candidates.add(scored.get(i).chunk);
        }

        // 语义向量召回 + RRF 混合重排
        StringBuilder vectorQuery = new StringBuilder(expandedQuery);
        for (String ind : normalizedIndicators) {
            vectorQuery.append(' ').append(ind);
        }
        List<HybridVectorRetriever.RankedChunk> vectorRanked =
                hybridVectorRetriever.rankBySemanticVector(vectorQuery.toString(), active);
        List<HealthKbChunk> result = hybridVectorRetriever.fuseWithRrf(bm25Candidates, vectorRanked, topK);

        // 若无关键词命中，兜底召回通用复查总则/趋势/合规切片，保证始终有权威依据
        if (result.isEmpty()) {
            for (HealthKbChunk chunk : active) {
                String code = safe(chunk.getDocCode());
                if ("KB_RECHECK_01".equals(code) || "KB_BMI_02".equals(code) || "KB_SAFETY_01".equals(code)) {
                    result.add(chunk);
                    if (result.size() >= topK) {
                        break;
                    }
                }
            }
        }
        return result;
    }

    /**
     * 二次校验模型输出的引用列表：
     * - 严格校验 chunkId（若缺 chunkId 则按 docCode）必须存在于本次召回集合 recalledChunks 中；
     * - 剔除所有伪造或未召回的幻觉引用；
     * - 用知识库真实 title / sourceName / docCode / chunkId 回填，防止模型篡改来源名称。
     */
    public List<AiCitationDto> verifyAndFilterCitations(List<AiCitationDto> modelCitations,
                                                        List<HealthKbChunk> recalledChunks) {
        if (recalledChunks == null || recalledChunks.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Integer, HealthKbChunk> byId = new LinkedHashMap<>();
        Map<String, HealthKbChunk> byDocCode = new LinkedHashMap<>();
        for (HealthKbChunk chunk : recalledChunks) {
            if (chunk == null) {
                continue;
            }
            if (chunk.getId() != null) {
                byId.put(chunk.getId(), chunk);
            }
            if (chunk.getDocCode() != null && !chunk.getDocCode().trim().isEmpty()) {
                byDocCode.put(chunk.getDocCode().trim().toUpperCase(Locale.ROOT), chunk);
            }
        }

        List<AiCitationDto> verified = new ArrayList<>();
        Set<String> seenKeys = new HashSet<>();

        if (modelCitations != null) {
            for (AiCitationDto candidate : modelCitations) {
                if (candidate == null) {
                    continue;
                }
                HealthKbChunk matched = null;
                if (candidate.getChunkId() != null) {
                    matched = byId.get(candidate.getChunkId());
                } else if (candidate.getDocCode() != null && !candidate.getDocCode().trim().isEmpty()) {
                    matched = byDocCode.get(candidate.getDocCode().trim().toUpperCase(Locale.ROOT));
                }
                if (matched == null) {
                    // 剔除伪造/幻觉引用
                    continue;
                }
                String dedupKey = matched.getId() != null ? ("ID:" + matched.getId()) : ("CODE:" + matched.getDocCode());
                if (seenKeys.add(dedupKey)) {
                    verified.add(toCitation(matched));
                }
            }
        }
        return verified;
    }

    public List<AiCitationDto> toCitations(List<HealthKbChunk> chunks) {
        if (chunks == null || chunks.isEmpty()) {
            return Collections.emptyList();
        }
        List<AiCitationDto> list = new ArrayList<>(chunks.size());
        for (HealthKbChunk chunk : chunks) {
            if (chunk != null) {
                list.add(toCitation(chunk));
            }
        }
        return list;
    }

    public AiCitationDto toCitation(HealthKbChunk chunk) {
        return new AiCitationDto(
                chunk.getId(),
                chunk.getDocCode(),
                chunk.getTitle(),
                chunk.getSourceName()
        );
    }

    public String formatPromptContext(List<HealthKbChunk> chunks) {
        if (chunks == null || chunks.isEmpty()) {
            return "本次未召回参考知识切片，citations 请输出空数组 []。";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("以下为系统从医学检验参考知识库召回的 Top-").append(chunks.size())
                .append(" 切片（回答中如需引用，citations 只能从下列 chunkId 中选取，严禁编造其他 chunkId）：\n");
        for (HealthKbChunk c : chunks) {
            sb.append("[chunkId=").append(c.getId())
                    .append(" | docCode=").append(safe(c.getDocCode()))
                    .append(" | title=").append(safe(c.getTitle()))
                    .append(" | sourceName=").append(safe(c.getSourceName()))
                    .append("]\n")
                    .append(safe(c.getContent())).append("\n\n");
        }
        return sb.toString().trim();
    }

    private Set<String> parseTags(String indicatorTags) {
        Set<String> tags = new HashSet<>();
        if (indicatorTags == null || indicatorTags.trim().isEmpty()) {
            return tags;
        }
        String[] parts = indicatorTags.split("[,，;；\\s]+");
        for (String p : parts) {
            String t = p.trim().toUpperCase(Locale.ROOT);
            if (!t.isEmpty()) {
                tags.add(t);
            }
        }
        return tags;
    }

    private Set<String> tokenize(String text) {
        return new LinkedHashSet<>(termFrequency(text).keySet());
    }

    private Map<String, Integer> termFrequency(String text) {
        Map<String, Integer> tf = new HashMap<>();
        if (text == null || text.trim().isEmpty()) {
            return tf;
        }
        String normalized = text.toUpperCase(Locale.ROOT);

        // 1. ASCII 词元（如 GLU, ALT, LDL-C, BMI, TSH）
        Matcher m = ASCII_TOKEN_PATTERN.matcher(normalized);
        while (m.find()) {
            increment(tf, m.group());
        }

        // 2. 中文字符 2-gram + 3-gram（无需外部中文分词依赖，高召回高精准）
        StringBuilder cjkRun = new StringBuilder();
        for (int i = 0; i < normalized.length(); i++) {
            char ch = normalized.charAt(i);
            if (isCjk(ch)) {
                cjkRun.append(ch);
            } else {
                addCjkNgrams(tf, cjkRun);
                cjkRun.setLength(0);
            }
        }
        addCjkNgrams(tf, cjkRun);
        return tf;
    }

    private void addCjkNgrams(Map<String, Integer> tf, StringBuilder run) {
        int len = run.length();
        if (len == 0) {
            return;
        }
        if (len == 1) {
            increment(tf, run.toString());
            return;
        }
        for (int i = 0; i <= len - 2; i++) {
            increment(tf, run.substring(i, i + 2));
        }
        for (int i = 0; i <= len - 3; i++) {
            increment(tf, run.substring(i, i + 3));
        }
    }

    private boolean isCjk(char ch) {
        return ch >= 0x4E00 && ch <= 0x9FFF;
    }

    private void increment(Map<String, Integer> tf, String token) {
        Integer cur = tf.get(token);
        tf.put(token, cur == null ? 1 : cur + 1);
    }

    private String safe(String s) {
        return s == null ? "" : s.trim();
    }

    private static final class ScoredChunk {
        final HealthKbChunk chunk;
        final double score;

        ScoredChunk(HealthKbChunk chunk, double score) {
            this.chunk = chunk;
            this.score = score;
        }
    }
}
