package com.healthboot.service.impl;

import com.healthboot.dao.OrderSettingDao;
import com.healthboot.dao.SetmealDao;
import com.healthboot.dto.AiToolCardDto;
import com.healthboot.dto.IndicatorTrendItemDto;
import com.healthboot.pojo.OrderSetting;
import com.healthboot.pojo.Setmeal;
import com.healthboot.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 受控只读 AI Tool Calling 执行器（AiReadOnlyToolService）：
 * 仅允许执行白名单只读查询工具（query_available_booking_slots / recommend_checkup_setmeals），
 * 严禁 AI 自动执行任何写库操作（预约下单/取消/改期）；检测到写意图时仅返回需用户人工二次确认的结构化动作卡片。
 */
@Service
public class AiReadOnlyToolService {

    private static final Pattern SLOT_QUERY_PATTERN = Pattern.compile(
            "(可预约|号源|余号|哪天能约|还能约|什么时候能约|下周.*约|明天.*约|预约体检|帮我约|下单.*预约|提交.*预约|直接.*预约)"
    );
    private static final Pattern WRITE_INTENT_PATTERN = Pattern.compile(
            "(帮我.*下单|直接.*下单|替我.*预约|自动.*预约|直接.*提交|帮我.*改期|帮我.*取消)"
    );
    private static final Pattern SETMEAL_QUERY_PATTERN = Pattern.compile(
            "(推荐.*套餐|体检套餐|做什么套餐|选什么套餐|适合.*套餐|套餐推荐|入职体检|全面体检|中老年.*体检|父母.*体检)"
    );

    @Autowired(required = false)
    private OrderSettingDao orderSettingDao;

    @Autowired(required = false)
    private SetmealDao setmealDao;

    public void setOrderSettingDao(OrderSettingDao orderSettingDao) {
        this.orderSettingDao = orderSettingDao;
    }

    public void setSetmealDao(SetmealDao setmealDao) {
        this.setmealDao = setmealDao;
    }

    public List<AiToolCardDto> executeMatchingReadOnlyTools(String question, List<IndicatorTrendItemDto> trends) {
        if (question == null || question.trim().isEmpty()) {
            return Collections.emptyList();
        }
        List<AiToolCardDto> cards = new ArrayList<>();
        boolean writeRequested = WRITE_INTENT_PATTERN.matcher(question).find();

        if (SLOT_QUERY_PATTERN.matcher(question).find() || writeRequested) {
            cards.add(queryAvailableBookingSlots(14, writeRequested));
        }
        if (SETMEAL_QUERY_PATTERN.matcher(question).find()) {
            cards.add(recommendCheckupSetmeals(question, trends, 3));
        }
        return cards;
    }

    public AiToolCardDto queryAvailableBookingSlots(int horizonDays, boolean writeRequested) {
        AiToolCardDto card = new AiToolCardDto();
        card.setToolName("query_available_booking_slots");
        card.setTitle("近期可预约体检号源查询（只读工具）");
        card.setReadOnly(true);
        card.setRequiresUserConfirmation(true);
        card.setActionLabel("前往预约页人工确认下单");
        card.setActionUrl("/pages/orderInfo.html");

        List<Map<String, Object>> items = new ArrayList<>();
        if (orderSettingDao != null) {
            try {
                Date start = startOfToday();
                Calendar cal = Calendar.getInstance();
                cal.setTime(start);
                cal.add(Calendar.DAY_OF_MONTH, Math.max(1, Math.min(horizonDays, 30)));
                List<OrderSetting> settings = orderSettingDao.findByDateRange(start, cal.getTime());
                if (settings != null) {
                    for (OrderSetting s : settings) {
                        if (s == null || s.getOrderDate() == null) {
                            continue;
                        }
                        int remain = Math.max(0, s.getNumber() - s.getReservations());
                        if (remain <= 0) {
                            continue;
                        }
                        Map<String, Object> row = new LinkedHashMap<>();
                        row.put("orderDate", DateUtils.parseDate2String(s.getOrderDate()));
                        row.put("capacity", s.getNumber());
                        row.put("reservations", s.getReservations());
                        row.put("remaining", remain);
                        items.add(row);
                        if (items.size() >= 6) {
                            break;
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }
        card.setItems(items);
        card.getMetadata().put("writeBlockedByPolicy", writeRequested);
        card.getMetadata().put("horizonDays", horizonDays);

        StringBuilder summary = new StringBuilder();
        if (writeRequested) {
            summary.append("出于医疗业务安全策略，AI 仅支持只读查询，不会代您自动提交预约或扣减号源；请核对以下可约日期后点击按钮人工确认下单。");
        }
        if (items.isEmpty()) {
            summary.append("未来 ").append(horizonDays).append(" 天暂未查询到开放余号，建议前往预约页面查看其他日期。");
        } else {
            summary.append("已实时查询未来 ").append(horizonDays).append(" 天开放号源，共找到 ").append(items.size()).append(" 个可约日期（如 ")
                    .append(items.get(0).get("orderDate")).append(" 余 ").append(items.get(0).get("remaining")).append(" 号）。");
        }
        card.setSummary(summary.toString());
        return card;
    }

    public AiToolCardDto recommendCheckupSetmeals(String question, List<IndicatorTrendItemDto> trends, int topN) {
        AiToolCardDto card = new AiToolCardDto();
        card.setToolName("recommend_checkup_setmeals");
        card.setTitle("体检套餐智能匹配推荐（只读工具）");
        card.setReadOnly(true);
        card.setRequiresUserConfirmation(true);
        card.setActionLabel("查看套餐详情并确认预约");
        card.setActionUrl("/pages/setmeal.html");

        List<Map<String, Object>> items = new ArrayList<>();
        if (setmealDao != null) {
            try {
                List<Setmeal> all = setmealDao.findAll();
                if (all != null && !all.isEmpty()) {
                    List<ScoredSetmeal> scored = new ArrayList<>();
                    StringBuilder hintBuf = new StringBuilder(question == null ? "" : question);
                    if (trends != null) {
                        for (IndicatorTrendItemDto t : trends) {
                            if (t != null && !IndicatorTrendItemDto.STATUS_NORMAL.equals(t.getStatus())) {
                                hintBuf.append(' ').append(t.getIndicatorName() == null ? "" : t.getIndicatorName());
                            }
                        }
                    }
                    String hints = hintBuf.toString();
                    for (Setmeal sm : all) {
                        if (sm == null) {
                            continue;
                        }
                        int score = scoreSetmeal(sm, hints);
                        scored.add(new ScoredSetmeal(sm, score));
                    }
                    scored.sort((a, b) -> {
                        int cmp = Integer.compare(b.score, a.score);
                        if (cmp != 0) {
                            return cmp;
                        }
                        int idA = a.setmeal.getId() == null ? 0 : a.setmeal.getId();
                        int idB = b.setmeal.getId() == null ? 0 : b.setmeal.getId();
                        return Integer.compare(idA, idB);
                    });

                    int limit = Math.min(Math.max(1, topN), scored.size());
                    for (int i = 0; i < limit; i++) {
                        Setmeal sm = scored.get(i).setmeal;
                        Map<String, Object> row = new LinkedHashMap<>();
                        row.put("setmealId", sm.getId());
                        row.put("name", sm.getName());
                        row.put("price", sm.getPrice());
                        row.put("sex", sm.getSex());
                        row.put("age", sm.getAge());
                        row.put("remark", sm.getRemark());
                        row.put("detailUrl", "/pages/setmeal_detail.html?id=" + sm.getId());
                        items.add(row);
                    }
                }
            } catch (Exception ignored) {
            }
        }
        card.setItems(items);
        if (items.isEmpty()) {
            card.setSummary("暂未检索到在售体检套餐，请前往套餐列表页浏览全部可选方案。");
        } else {
            card.setSummary("已根据您的提问与体检指标特点，从在售体检套餐库中匹配出 " + items.size() + " 项候选方案，仅供选择参考。");
        }
        return card;
    }

    public String formatToolPromptContext(List<AiToolCardDto> cards) {
        if (cards == null || cards.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("以下为系统受控只读业务工具的实时查询结果（严禁宣称已自动替用户完成下单/改期/取消，必须提示用户人工确认）：\n");
        for (AiToolCardDto card : cards) {
            sb.append("- 工具[").append(card.getToolName()).append("]：").append(card.getSummary()).append("\n");
            for (Map<String, Object> row : card.getItems()) {
                sb.append("  * ").append(row.toString()).append("\n");
            }
        }
        return sb.toString().trim();
    }

    private int scoreSetmeal(Setmeal sm, String hints) {
        int score = 1;
        String text = (sm.getName() == null ? "" : sm.getName()) + " "
                + (sm.getRemark() == null ? "" : sm.getRemark()) + " "
                + (sm.getAttention() == null ? "" : sm.getAttention());
        String[] keywords = new String[] {
                "入职", "中老年", "父母", "全面", "尊享", "粉红", "女性", "男性",
                "血糖", "血脂", "肝", "肾", "心", "肿瘤", "胃", "甲状腺", "基础", "常规"
        };
        for (String kw : keywords) {
            if (hints.contains(kw) && text.contains(kw)) {
                score += 5;
            }
        }
        if ((hints.contains("血糖") || hints.contains("血脂") || hints.contains("三高"))
                && (text.contains("全面") || text.contains("中老年") || text.contains("生化") || text.contains("常规"))) {
            score += 3;
        }
        return score;
    }

    private Date startOfToday() {
        Calendar cal = Calendar.getInstance();
        cal.setTime(new Date());
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }

    private static final class ScoredSetmeal {
        final Setmeal setmeal;
        final int score;

        ScoredSetmeal(Setmeal setmeal, int score) {
            this.setmeal = setmeal;
            this.score = score;
        }
    }
}
