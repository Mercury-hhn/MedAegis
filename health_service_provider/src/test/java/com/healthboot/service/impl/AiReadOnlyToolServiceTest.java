package com.healthboot.service.impl;

import com.github.pagehelper.Page;
import com.healthboot.dao.OrderSettingDao;
import com.healthboot.dao.SetmealDao;
import com.healthboot.dto.AiToolCardDto;
import com.healthboot.pojo.OrderSetting;
import com.healthboot.pojo.Setmeal;
import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * Phase V3-4 受控只读 Tool Calling 单测：
 * 验证号源查询工具、体检套餐推荐工具、以及写意图触发人工确认护栏（绝不自动下单）。
 */
public class AiReadOnlyToolServiceTest {

    @Test
    public void testReadOnlySlotQueryAndWriteIntentRequiresHumanConfirmation() {
        AiReadOnlyToolService toolService = new AiReadOnlyToolService();
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, 2);
        final OrderSetting openDay = new OrderSetting(cal.getTime(), 30);
        openDay.setReservations(12);

        toolService.setOrderSettingDao(new OrderSettingDao() {
            @Override public OrderSetting findCountByOrderDate(String orderDate) { return null; }
            @Override public void add(OrderSetting orderSetting) {}
            @Override public void undate(OrderSetting orderSetting) {}
            @Override public List<OrderSetting> getOrderSettingByMonth(Map<String, String> map) { return Collections.emptyList(); }
            @Override public OrderSetting findByOrderDate(Date date) { return openDay; }
            @Override public List<OrderSetting> findByDateRange(Date startDate, Date endDate) { return Collections.singletonList(openDay); }
            @Override public void editReservationsByOrderDate(OrderSetting orderSetting) {}
            @Override public int incReservationsByOrderDate(Date date) { return 0; }
            @Override public int decReservationsByOrderDate(Date date) { return 0; }
        });

        List<AiToolCardDto> cards = toolService.executeMatchingReadOnlyTools("直接帮我把后天的体检预约下单提交了", Collections.emptyList());
        Assert.assertEquals(1, cards.size());
        AiToolCardDto card = cards.get(0);
        Assert.assertEquals("query_available_booking_slots", card.getToolName());
        Assert.assertTrue(card.isReadOnly());
        Assert.assertTrue(card.isRequiresUserConfirmation());
        Assert.assertEquals(Boolean.TRUE, card.getMetadata().get("writeBlockedByPolicy"));
        Assert.assertTrue(card.getSummary().contains("不会代您自动提交预约"));
        Assert.assertEquals(1, card.getItems().size());
        Assert.assertEquals(Integer.valueOf(18), card.getItems().get(0).get("remaining"));
    }

    @Test
    public void testSetmealRecommendationMatchesKeywords() {
        AiReadOnlyToolService toolService = new AiReadOnlyToolService();
        Setmeal s1 = new Setmeal();
        s1.setId(1);
        s1.setName("入职基础体检套餐");
        s1.setPrice(280f);
        s1.setRemark("适合年轻职场入职常规检查");

        Setmeal s2 = new Setmeal();
        s2.setId(2);
        s2.setName("中老年心脑血管与血糖血脂全面体检套餐");
        s2.setPrice(980f);
        s2.setRemark("重点筛查空腹血糖、血脂四项、颈动脉超声与心电图");

        toolService.setSetmealDao(new SetmealDao() {
            @Override public void addSetmeal(Setmeal setmeal) {}
            @Override public void setSetmealIdAndCheckGroupId(Map map) {}
            @Override public Page<Setmeal> selectByCondition(String queryString) { return null; }
            @Override public List<Setmeal> findAll() { return Arrays.asList(s1, s2); }
            @Override public List<Setmeal> findAllByKeyword(String keyword) { return Arrays.asList(s1, s2); }
            @Override public Setmeal findById(int id) { return s2; }
            @Override public List<Map<String, Object>> findSetmealCount() { return Collections.emptyList(); }
            @Override public List<String> findCheckGroupIdsBySetMealId(String setMealId) { return Collections.emptyList(); }
            @Override public void editSetmeal(Setmeal setmeal) {}
            @Override public void deleteSetmealAndCheckgroup(Integer setmealId) {}
            @Override public void deleteSetmealById(Integer setMealId) {}
            @Override public List<Setmeal> findAllSetmeal() { return Arrays.asList(s1, s2); }
            @Override public List<String> findSetmealNameById(Integer setmealId) { return Collections.emptyList(); }
        });

        List<AiToolCardDto> cards = toolService.executeMatchingReadOnlyTools("我有血脂和血糖偏高，帮我推荐中老年全面体检套餐", Collections.emptyList());
        Assert.assertEquals(1, cards.size());
        Assert.assertEquals("recommend_checkup_setmeals", cards.get(0).getToolName());
        Assert.assertTrue(cards.get(0).isReadOnly());
        Assert.assertEquals(Integer.valueOf(2), cards.get(0).getItems().get(0).get("setmealId"));
    }
}
