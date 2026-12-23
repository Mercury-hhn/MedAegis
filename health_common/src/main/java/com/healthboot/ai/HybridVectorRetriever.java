package com.healthboot.ai;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.healthboot.pojo.HealthKbChunk;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Hybrid RAG 语义向量召回器（支持外置 OpenAI 兼容 Embedding API，未配置 Key 时无缝降级为
 * “临床口语同义概念扩展 + 256 维特征哈希 L2 归一化语义向量”），并与 BM25 执行 Reciprocal Rank Fusion (RRF) 融合。
 */
public class HybridVectorRetriever {

    public static final int LOCAL_VECTOR_DIM = 256;
    public static final double RRF_K = 60.0;

    private static final Pattern ASCII_TOKEN_PATTERN = Pattern.compile("[a-zA-Z0-9_\\-]{2,}");
    private static final ConcurrentHashMap<String, double[]> EMBEDDING_CACHE = new ConcurrentHashMap<>();

    // 口语化症状/日常描述 -> 标准医学检验指标语义扩展映射表（弥补纯关键词 BM25 对口语问法召回不足）
    private static final List<ConceptExpansion> COLLOQUIAL_CONCEPTS = Arrays.asList(
            new ConceptExpansion(
                    Arrays.asList("口干", "多饮", "总渴", "夜尿多", "尿多", "吃得多瘦", "甜食", "控糖", "糖耐量"),
                    "GLU 空腹血糖 糖化血红蛋白 HbA1c 血糖代谢 糖尿病前期"
            ),
            new ConceptExpansion(
                    Arrays.asList("大脚趾", "脚趾痛", "关节红肿", "关节胀痛", "喝啤酒", "吃海鲜", "嘌呤", "痛风"),
                    "UA 尿酸 高尿酸 肾功能 代谢 嘌呤"
            ),
            new ConceptExpansion(
                    Arrays.asList("怕冷", "手抖", "脖子粗", "爱掉头发", "掉发", "没精神发胖", "心慌出汗", "甲功"),
                    "TSH FT3 FT4 甲状腺 甲状腺功能 甲状腺结节"
            ),
            new ConceptExpansion(
                    Arrays.asList("喝酒多", "应酬喝酒", "右上腹", "发胀乏力", "眼黄", "转氨酶", "护肝", "熬夜伤肝", "肥肉脂肪"),
                    "ALT AST GGT 肝功能 谷丙转氨酶 谷草转氨酶 脂肪肝 肝脏"
            ),
            new ConceptExpansion(
                    Arrays.asList("油腻", "血稠", "血管堵", "动脉硬化", "低密度", "高密度", "甘油三酯"),
                    "TC TG LDL-C HDL-C 总胆固醇 血脂 血脂代谢 动脉粥样硬化"
            ),
            new ConceptExpansion(
                    Arrays.asList("头晕", "后脑勺胀", "高压", "低压", "吃得咸", "重口味", "高血压"),
                    "SBP DBP 血压 收缩压 舒张压 高血压"
            ),
            new ConceptExpansion(
                    Arrays.asList("反酸", "烧心", "胃胀", "胃痛", "口臭", "共餐传染", "吹气检查"),
                    "Hp 幽门螺杆菌 碳13 碳14 胃部"
            ),
            new ConceptExpansion(
                    Arrays.asList("腰背痛", "腿抽筋", "易骨折", "缺钙", "骨质疏松", "晒太阳"),
                    "BMD 骨密度 骨量减少 骨质疏松"
            ),
            new ConceptExpansion(
                    Arrays.asList("抽烟", "老咳嗽", "肺部阴影", "磨玻璃", "胸部CT", "胸片"),
                    "肺结节 胸部CT 呼吸 结节随访"
            ),
            new ConceptExpansion(
                    Arrays.asList("心跳快", "心悸", "胸闷", "心律不齐", "早搏", "ST段"),
                    "ECG 心电图 心律 心血管"
            ),
            new ConceptExpansion(
                    Arrays.asList("泡沫尿", "水肿", "肾不好", "肌酐", "尿蛋白"),
                    "CREA BUN 尿常规 肾功能 肌酐 尿蛋白"
            ),
            new ConceptExpansion(
                    Arrays.asList("脸色白", "蹲起头晕", "贫血", "发炎", "白细胞", "血小板"),
                    "WBC RBC HGB PLT 血常规 血红蛋白 贫血"
            )
    );

    /**
     * 对口语化查询做语义概念扩展，供向量化与混合检索共用。
     */
    public String expandColloquialQuery(String query) {
        if (query == null || query.trim().isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(query.trim());
        for (ConceptExpansion concept : COLLOQUIAL_CONCEPTS) {
            for (String trigger : concept.triggers) {
                if (query.contains(trigger)) {
                    sb.append(' ').append(concept.expansion);
                    break;
                }
            }
        }
        return sb.toString();
    }

    /**
     * 计算查询文本与所有启用切片的语义向量余弦相似度并按降序返回排名。
     */
    public List<RankedChunk> rankBySemanticVector(String query, List<HealthKbChunk> activeChunks) {
        if (activeChunks == null || activeChunks.isEmpty()) {
            return Collections.emptyList();
        }
        String expandedQuery = expandColloquialQuery(query);
        if (expandedQuery.trim().isEmpty()) {
            return Collections.emptyList();
        }
        double[] queryVec = embedText("Q:" + expandedQuery, expandedQuery);
        if (queryVec == null) {
            return Collections.emptyList();
        }

        List<RankedChunk> list = new ArrayList<>(activeChunks.size());
        for (HealthKbChunk chunk : activeChunks) {
            String docText = safe(chunk.getTitle()) + " " + safe(chunk.getCategory()) + " "
                    + safe(chunk.getIndicatorTags()) + " " + safe(chunk.getContent());
            String cacheKey = "C:" + (chunk.getId() == null ? chunk.getDocCode() : chunk.getId()) + ":" + docText.hashCode();
            double[] docVec = embedText(cacheKey, docText);
            double sim = cosineSimilarity(queryVec, docVec);
            if (sim > 0.0) {
                list.add(new RankedChunk(chunk, sim));
            }
        }

        Collections.sort(list, new Comparator<RankedChunk>() {
            @Override
            public int compare(RankedChunk a, RankedChunk b) {
                int cmp = Double.compare(b.score, a.score);
                if (cmp != 0) {
                    return cmp;
                }
                int idA = a.chunk.getId() == null ? 0 : a.chunk.getId();
                int idB = b.chunk.getId() == null ? 0 : b.chunk.getId();
                return Integer.compare(idA, idB);
            }
        });
        return list;
    }

    /**
     * Reciprocal Rank Fusion（RRF）融合 BM25 列表与语义向量列表。
     */
    public List<HealthKbChunk> fuseWithRrf(List<HealthKbChunk> bm25Ranked,
                                           List<RankedChunk> vectorRanked,
                                           int topK) {
        Map<String, Double> rrfScores = new LinkedHashMap<>();
        Map<String, HealthKbChunk> chunkByKey = new LinkedHashMap<>();

        if (bm25Ranked != null) {
            for (int i = 0; i < bm25Ranked.size(); i++) {
                HealthKbChunk c = bm25Ranked.get(i);
                String key = chunkKey(c);
                chunkByKey.put(key, c);
                double add = 1.15 / (RRF_K + i + 1);
                rrfScores.put(key, (rrfScores.containsKey(key) ? rrfScores.get(key) : 0.0) + add);
            }
        }
        if (vectorRanked != null) {
            for (int i = 0; i < vectorRanked.size(); i++) {
                RankedChunk rc = vectorRanked.get(i);
                if (rc.score < 0.08) {
                    continue;
                }
                String key = chunkKey(rc.chunk);
                chunkByKey.putIfAbsent(key, rc.chunk);
                // 高余弦相似度给予温和加权，增强口语问法命中率
                double weight = rc.score >= 0.30 ? 1.25 : 0.95;
                double add = weight / (RRF_K + i + 1);
                rrfScores.put(key, (rrfScores.containsKey(key) ? rrfScores.get(key) : 0.0) + add);
            }
        }

        List<Map.Entry<String, Double>> entries = new ArrayList<>(rrfScores.entrySet());
        Collections.sort(entries, new Comparator<Map.Entry<String, Double>>() {
            @Override
            public int compare(Map.Entry<String, Double> a, Map.Entry<String, Double> b) {
                return Double.compare(b.getValue(), a.getValue());
            }
        });

        List<HealthKbChunk> result = new ArrayList<>();
        for (int i = 0; i < Math.min(topK, entries.size()); i++) {
            result.add(chunkByKey.get(entries.get(i).getKey()));
        }
        return result;
    }

    public double[] embedText(String cacheKey, String text) {
        if (cacheKey != null && cacheKey.startsWith("C:")) {
            double[] cached = EMBEDDING_CACHE.get(cacheKey);
            if (cached != null) {
                return cached;
            }
        }
        double[] remote = tryRemoteEmbedding(text);
        double[] vec = remote != null ? remote : buildLocalSemanticVector(text);
        if (cacheKey != null && cacheKey.startsWith("C:") && vec != null) {
            EMBEDDING_CACHE.put(cacheKey, vec);
        }
        return vec;
    }

    private double[] tryRemoteEmbedding(String text) {
        String apiKey = AiEnvConfig.get("AI_EMBEDDING_API_KEY", "ai.embedding.api.key", "");
        String baseUrl = AiEnvConfig.get("AI_EMBEDDING_BASE_URL", "ai.embedding.base-url", "");
        String model = AiEnvConfig.get("AI_EMBEDDING_MODEL", "ai.embedding.model", "text-embedding-3-small");
        if (apiKey == null || apiKey.trim().isEmpty() || baseUrl == null || baseUrl.trim().isEmpty()) {
            return null;
        }
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(baseUrl).openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setRequestProperty("Authorization", "Bearer " + apiKey);
            conn.setConnectTimeout(2500);
            conn.setReadTimeout(4000);
            conn.setDoOutput(true);

            JSONObject payload = new JSONObject();
            payload.put("model", model);
            payload.put("input", text.length() > 1500 ? text.substring(0, 1500) : text);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(payload.toJSONString().getBytes(StandardCharsets.UTF_8));
                os.flush();
            }
            if (conn.getResponseCode() != 200) {
                return null;
            }
            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line);
                }
            }
            JSONObject root = JSON.parseObject(sb.toString());
            JSONArray data = root == null ? null : root.getJSONArray("data");
            if (data == null || data.isEmpty()) {
                return null;
            }
            JSONArray emb = data.getJSONObject(0).getJSONArray("embedding");
            if (emb == null || emb.isEmpty()) {
                return null;
            }
            double[] vec = new double[emb.size()];
            for (int i = 0; i < emb.size(); i++) {
                vec[i] = emb.getDoubleValue(i);
            }
            return normalize(vec);
        } catch (Exception ignored) {
            return null;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    /**
     * 本地确定性 256 维 L2 归一化语义哈希向量（融合临床概念扩展、ASCII 医学缩写加权、中文 2/3-gram）。
     */
    public double[] buildLocalSemanticVector(String text) {
        double[] vec = new double[LOCAL_VECTOR_DIM];
        if (text == null || text.trim().isEmpty()) {
            return vec;
        }
        String normalized = text.toUpperCase(Locale.ROOT);
        Map<String, Double> weights = new HashMap<>();

        // 医学缩写 / 指标代码更高权重
        Matcher m = ASCII_TOKEN_PATTERN.matcher(normalized);
        while (m.find()) {
            String tok = m.group();
            addWeight(weights, "ASC:" + tok, 2.2);
        }

        // 中文字符 2-gram / 3-gram
        StringBuilder cjk = new StringBuilder();
        for (int i = 0; i < normalized.length(); i++) {
            char ch = normalized.charAt(i);
            if (ch >= 0x4E00 && ch <= 0x9FFF) {
                cjk.append(ch);
            } else {
                accumulateCjk(weights, cjk);
                cjk.setLength(0);
            }
        }
        accumulateCjk(weights, cjk);

        // 带符号双哈希投影（Signed Feature Hashing），降低哈希冲突误差
        for (Map.Entry<String, Double> entry : weights.entrySet()) {
            int h = entry.getKey().hashCode();
            int bucket = Math.floorMod(h, LOCAL_VECTOR_DIM);
            double sign = ((h & 0x10000) == 0) ? 1.0 : -1.0;
            vec[bucket] += sign * (1.0 + Math.log(1.0 + entry.getValue()));
        }
        return normalize(vec);
    }

    public static double cosineSimilarity(double[] a, double[] b) {
        if (a == null || b == null || a.length == 0 || a.length != b.length) {
            return 0.0;
        }
        double dot = 0.0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
        }
        return Math.max(0.0, Math.min(1.0, dot));
    }

    private double[] normalize(double[] vec) {
        double normSq = 0.0;
        for (double v : vec) {
            normSq += v * v;
        }
        if (normSq <= 1e-12) {
            return vec;
        }
        double inv = 1.0 / Math.sqrt(normSq);
        for (int i = 0; i < vec.length; i++) {
            vec[i] *= inv;
        }
        return vec;
    }

    private void accumulateCjk(Map<String, Double> weights, StringBuilder run) {
        int len = run.length();
        if (len == 0) {
            return;
        }
        if (len == 1) {
            addWeight(weights, "C1:" + run.toString(), 0.6);
            return;
        }
        for (int i = 0; i <= len - 2; i++) {
            addWeight(weights, "C2:" + run.substring(i, i + 2), 1.0);
        }
        for (int i = 0; i <= len - 3; i++) {
            addWeight(weights, "C3:" + run.substring(i, i + 3), 1.4);
        }
    }

    private void addWeight(Map<String, Double> map, String token, double delta) {
        Double cur = map.get(token);
        map.put(token, cur == null ? delta : cur + delta);
    }

    private String chunkKey(HealthKbChunk chunk) {
        if (chunk == null) {
            return "";
        }
        if (chunk.getId() != null) {
            return "ID:" + chunk.getId();
        }
        return "CODE:" + safe(chunk.getDocCode());
    }

    private String safe(String s) {
        return s == null ? "" : s.trim();
    }

    public static final class RankedChunk {
        public final HealthKbChunk chunk;
        public final double score;

        public RankedChunk(HealthKbChunk chunk, double score) {
            this.chunk = chunk;
            this.score = score;
        }
    }

    private static final class ConceptExpansion {
        final List<String> triggers;
        final String expansion;

        ConceptExpansion(List<String> triggers, String expansion) {
            this.triggers = triggers;
            this.expansion = expansion;
        }
    }
}
