package com.healthboot.ai;

import com.healthboot.pojo.HealthKbChunk;
import org.junit.Assert;
import org.junit.Test;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Phase V3-4 单元测试：
 * 1. Hybrid RAG（BM25 + 语义向量 RRF 融合 + 口语化症状概念扩展）精准召回无医学缩写的口语描述；
 * 2. Redis 多轮对话记忆滑动窗口摘要压缩 + PII 手机号/身份证/邮箱自动脱敏。
 */
public class HybridRagAndMemoryTest {

    @Test
    public void testHybridRagRecallsColloquialSymptomsWithoutMedicalAcronyms() {
        HealthKbChunk glu = makeChunk(1, "KB_GLU_01", "空腹血糖（GLU）升高解读", "血糖代谢", "GLU,空腹血糖,血糖",
                "空腹血糖参考范围 3.9-6.1 mmol/L，高于 6.1 提示血糖偏高需复查糖化血红蛋白。");
        HealthKbChunk ua = makeChunk(2, "KB_UA_01", "血尿酸（UA）升高与痛风风险科普", "肾功能代谢", "UA,尿酸,高尿酸",
                "血尿酸升高常与高嘌呤饮食有关，建议限制啤酒与海鲜摄入并多饮水。");
        HealthKbChunk tsh = makeChunk(3, "KB_THYROID_01", "促甲状腺激素（TSH）异常解读", "甲状腺", "TSH,FT3,FT4,甲状腺",
                "TSH 异常提示甲状腺功能波动，建议结合 FT3/FT4 复查甲功五项。");
        HealthKbChunk alt = makeChunk(4, "KB_LIVER_01", "谷丙转氨酶（ALT）偏高解读", "肝功能", "ALT,AST,肝功能,脂肪肝",
                "ALT 升高常见于脂肪肝、熬夜或饮酒后肝细胞一过性受损。");
        List<HealthKbChunk> corpus = Arrays.asList(glu, ua, tsh, alt);

        KbRankerAndCitationVerifier ranker = new KbRankerAndCitationVerifier();

        // 纯口语提问（完全不包含 GLU / 血糖 二字）-> 应精准召回 KB_GLU_01
        List<HealthKbChunk> res1 = ranker.retrieveTopK("最近老是口干多饮、夜尿变多，体检该重点查什么？", Collections.<String>emptyList(), corpus, 2);
        Assert.assertFalse(res1.isEmpty());
        Assert.assertEquals("KB_GLU_01", res1.get(0).getDocCode());

        // 纯口语提问（喝啤酒吃海鲜大脚趾关节痛，不含 UA / 尿酸）-> 应精准召回 KB_UA_01
        List<HealthKbChunk> res2 = ranker.retrieveTopK("经常喝啤酒吃海鲜后大脚趾关节红肿胀痛，体检该看哪项？", Collections.<String>emptyList(), corpus, 2);
        Assert.assertFalse(res2.isEmpty());
        Assert.assertEquals("KB_UA_01", res2.get(0).getDocCode());

        // 纯口语提问（怕冷、爱掉头发）-> 应精准召回 KB_THYROID_01
        List<HealthKbChunk> res3 = ranker.retrieveTopK("最近特别怕冷而且爱掉头发，体检该查哪方面？", Collections.<String>emptyList(), corpus, 2);
        Assert.assertFalse(res3.isEmpty());
        Assert.assertEquals("KB_THYROID_01", res3.get(0).getDocCode());
    }

    @Test
    public void testMultiTurnSessionMemoryPiiScrubAndSlidingCompaction() {
        String scrubbed = AiSessionMemoryHelper.scrubPii(
                "我手机号是13812345678，身份证320102199001011234，邮箱zhangsan@example.com，请问血糖偏高怎么办？");
        Assert.assertFalse(scrubbed.contains("13812345678"));
        Assert.assertFalse(scrubbed.contains("320102199001011234"));
        Assert.assertFalse(scrubbed.contains("zhangsan@example.com"));
        Assert.assertTrue(scrubbed.contains("138****5678"));
        Assert.assertTrue(scrubbed.contains("3201**********1234"));

        JedisPool pool = connectLocalRedisIfAvailable();
        if (pool == null) {
            return;
        }
        String sid = "sess_v3_" + UUID.randomUUID().toString().substring(0, 8);
        AiSessionMemoryHelper helper = new AiSessionMemoryHelper(pool, 2, 120);
        try {
            helper.appendTurn(82, sid, "第1轮：我手机13812345678，空腹血糖6.4", "建议控制精制碳水并2-4周复查。");
            helper.appendTurn(82, sid, "第2轮：那甘油三酯2.3呢？", "建议清淡饮食并坚持有氧运动。");
            helper.appendTurn(82, sid, "第3轮：什么时候复查合适？", "建议1-3个月后空腹复查血脂与血糖。");

            String promptCtx = helper.loadPromptContext(82, sid);
            Assert.assertTrue("超出滑动窗口2轮后应自动生成早期摘要", promptCtx.contains("早期对话要点摘要"));
            Assert.assertTrue("最近2轮应完整保留", promptCtx.contains("甘油三酯") && promptCtx.contains("什么时候复查"));
            Assert.assertFalse("记忆缓存中严禁出现明文手机号", promptCtx.contains("13812345678"));
            Assert.assertTrue("手机号应脱敏留存", promptCtx.contains("138****5678"));
        } finally {
            helper.clearSession(82, sid);
            pool.close();
        }
    }

    private HealthKbChunk makeChunk(int id, String code, String title, String cat, String tags, String content) {
        HealthKbChunk c = new HealthKbChunk();
        c.setId(id);
        c.setDocCode(code);
        c.setTitle(title);
        c.setCategory(cat);
        c.setIndicatorTags(tags);
        c.setContent(content);
        c.setSourceName("《临床检验科普手册》");
        c.setEnabled(1);
        return c;
    }

    private JedisPool connectLocalRedisIfAvailable() {
        int[] ports = new int[] {
                AiEnvConfig.getInt("HEALTH_REDIS_PORT", "spring.redis.port", 6380),
                6380,
                6379
        };
        String password = AiEnvConfig.get("HEALTH_REDIS_PASSWORD", "spring.redis.password", "123456");
        for (int port : ports) {
            JedisPoolConfig cfg = new JedisPoolConfig();
            cfg.setMaxTotal(8);
            JedisPool pool = new JedisPool(cfg, "127.0.0.1", port, 1500, password);
            try (Jedis j = pool.getResource()) {
                if ("PONG".equalsIgnoreCase(j.ping())) {
                    return pool;
                }
            } catch (Exception ignored) {
                pool.close();
            }
        }
        return null;
    }
}
