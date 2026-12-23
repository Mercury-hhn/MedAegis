package com.healthboot.ai;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 基于 Redis 的多轮会话短期记忆管理器（滑动窗口 + 超长摘要压缩 + PII 隐私自动脱敏）：
 * - 键名：AI:MEM:<memberId>:<sessionId>，默认 TTL 30 分钟；
 * - 保留最近 MAX_RECENT_TURNS 轮完整问答，更早轮次自动压缩进 rollingSummary，防止 Prompt 无限膨胀；
 * - 写入前自动对手机号、身份证号与邮箱做脱敏处理，严禁在会话缓存中明文留存敏感 PII。
 */
public class AiSessionMemoryHelper {

    public static final int DEFAULT_MAX_RECENT_TURNS = 4;
    public static final int DEFAULT_TTL_SECONDS = 1800;
    private static final int MAX_TURN_CHARS = 240;
    private static final int MAX_SUMMARY_CHARS = 500;

    private static final Pattern PHONE_PATTERN = Pattern.compile("(?<!\\d)(1[3-9]\\d)\\d{4}(\\d{4})(?!\\d)");
    private static final Pattern IDCARD_PATTERN = Pattern.compile("(?<![0-9A-Za-z])([1-9]\\d{3})\\d{10}(\\d{3}[0-9Xx])(?![0-9A-Za-z])");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("([A-Za-z0-9._%+-]{1,2})[A-Za-z0-9._%+-]*(@[A-Za-z0-9.-]+\\.[A-Za-z]{2,})");

    private final JedisPool jedisPool;
    private final int maxRecentTurns;
    private final int ttlSeconds;

    public AiSessionMemoryHelper(JedisPool jedisPool) {
        this(jedisPool, DEFAULT_MAX_RECENT_TURNS, DEFAULT_TTL_SECONDS);
    }

    public AiSessionMemoryHelper(JedisPool jedisPool, int maxRecentTurns, int ttlSeconds) {
        this.jedisPool = jedisPool;
        this.maxRecentTurns = maxRecentTurns <= 0 ? DEFAULT_MAX_RECENT_TURNS : maxRecentTurns;
        this.ttlSeconds = ttlSeconds <= 0 ? DEFAULT_TTL_SECONDS : ttlSeconds;
    }

    public static String memoryKey(Integer memberId, String sessionId) {
        String mid = memberId == null ? "ANON" : String.valueOf(memberId);
        String sid = (sessionId == null || sessionId.trim().isEmpty()) ? "default" : sessionId.trim().replaceAll("[^A-Za-z0-9_-]", "");
        if (sid.isEmpty()) {
            sid = "default";
        }
        return "AI:MEM:" + mid + ":" + sid;
    }

    /**
     * 对话记忆入库前执行 PII 脱敏（手机号/身份证号/邮箱）。
     */
    public static String scrubPii(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        String out = PHONE_PATTERN.matcher(text).replaceAll("$1****$2");
        out = IDCARD_PATTERN.matcher(out).replaceAll("$1**********$2");
        out = EMAIL_PATTERN.matcher(out).replaceAll("$1***$2");
        return out;
    }

    public String loadPromptContext(Integer memberId, String sessionId) {
        if (jedisPool == null || memberId == null || sessionId == null || sessionId.trim().isEmpty()) {
            return "";
        }
        MemoryState state = loadState(memoryKey(memberId, sessionId));
        if (state == null || (state.summary.isEmpty() && state.turns.isEmpty())) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        if (!state.summary.isEmpty()) {
            sb.append("早期对话要点摘要：").append(state.summary).append("\n");
        }
        if (!state.turns.isEmpty()) {
            sb.append("最近对话记录（共 ").append(state.turns.size()).append(" 轮）：\n");
            for (int i = 0; i < state.turns.size(); i++) {
                Turn t = state.turns.get(i);
                sb.append("第").append(i + 1).append("轮 用户：").append(t.user)
                        .append(" | 助手：").append(t.assistant).append("\n");
            }
        }
        return sb.toString().trim();
    }

    public void appendTurn(Integer memberId, String sessionId, String userQuestion, String assistantSummary) {
        if (jedisPool == null || memberId == null || sessionId == null || sessionId.trim().isEmpty()) {
            return;
        }
        String key = memoryKey(memberId, sessionId);
        MemoryState state = loadState(key);
        if (state == null) {
            state = new MemoryState();
        }
        String safeUser = limit(scrubPii(userQuestion), MAX_TURN_CHARS);
        String safeAssistant = limit(scrubPii(assistantSummary), MAX_TURN_CHARS);
        if (safeUser.isEmpty() && safeAssistant.isEmpty()) {
            return;
        }
        state.turns.add(new Turn(safeUser, safeAssistant));

        // 超过滑动窗口时将最旧一轮折叠压缩进 rollingSummary
        while (state.turns.size() > maxRecentTurns) {
            Turn evicted = state.turns.remove(0);
            String compactPiece = "曾问[" + limit(evicted.user, 45) + "]→答[" + limit(evicted.assistant, 60) + "]";
            if (state.summary.isEmpty()) {
                state.summary = compactPiece;
            } else {
                state.summary = limit(state.summary + "；" + compactPiece, MAX_SUMMARY_CHARS);
            }
        }
        saveState(key, state);
    }

    public void clearSession(Integer memberId, String sessionId) {
        if (jedisPool == null || memberId == null || sessionId == null || sessionId.trim().isEmpty()) {
            return;
        }
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.del(memoryKey(memberId, sessionId));
        } catch (Exception ignored) {
        }
    }

    MemoryState loadState(String key) {
        try (Jedis jedis = jedisPool.getResource()) {
            String raw = jedis.get(key);
            if (raw == null || raw.trim().isEmpty()) {
                return null;
            }
            JSONObject obj = JSON.parseObject(raw);
            if (obj == null) {
                return null;
            }
            MemoryState state = new MemoryState();
            state.summary = obj.getString("summary") == null ? "" : obj.getString("summary");
            JSONArray arr = obj.getJSONArray("turns");
            if (arr != null) {
                for (int i = 0; i < arr.size(); i++) {
                    JSONObject item = arr.getJSONObject(i);
                    if (item != null) {
                        state.turns.add(new Turn(
                                item.getString("u") == null ? "" : item.getString("u"),
                                item.getString("a") == null ? "" : item.getString("a")
                        ));
                    }
                }
            }
            return state;
        } catch (Exception ignored) {
            return null;
        }
    }

    private void saveState(String key, MemoryState state) {
        try (Jedis jedis = jedisPool.getResource()) {
            JSONObject obj = new JSONObject();
            obj.put("summary", state.summary);
            JSONArray arr = new JSONArray();
            for (Turn t : state.turns) {
                JSONObject item = new JSONObject();
                item.put("u", t.user);
                item.put("a", t.assistant);
                arr.add(item);
            }
            obj.put("turns", arr);
            jedis.setex(key, ttlSeconds, obj.toJSONString());
        } catch (Exception ignored) {
        }
    }

    private String limit(String text, int max) {
        if (text == null) {
            return "";
        }
        String t = text.trim().replaceAll("\\s+", " ");
        return t.length() <= max ? t : t.substring(0, max) + "...";
    }

    static final class MemoryState {
        String summary = "";
        List<Turn> turns = new ArrayList<>();
    }

    static final class Turn {
        final String user;
        final String assistant;

        Turn(String user, String assistant) {
            this.user = user;
            this.assistant = assistant;
        }
    }
}
