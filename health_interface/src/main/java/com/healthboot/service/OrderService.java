package com.healthboot.service;

import com.healthboot.dto.StockReconcileReportDto;
import com.healthboot.entity.Conditions;
import com.healthboot.entity.PageResult;
import com.healthboot.entity.Result;
import com.healthboot.pojo.Order;

import java.util.List;
import java.util.Map;

public interface OrderService {
    // 体检预约
    Result order(Map map) throws Exception;

    Result submit(Map dataMap);

    /**
     * 签发一次性预约幂等令牌（防前端连点与重试双单）
     */
    String issueIdempotencyToken(Integer memberId);

    List<Map<String, Object>> listSlotOptions(String orderDate, Integer addressId);

    Map findById(Integer id) throws Exception;

    List<Order> findByMemberIdWithCondition(Integer memberId);

    List<Map> findAll4OrderAndSetmeal(Integer memberId);

    List<Map> findSetmealByIdAndDate(Integer memberId, String startDate, String endDate, String setmealName);

    Map findAllDataByOrderId(Integer orderId);

    // 分页查询
    PageResult findByPageAndCondition(Conditions conditions);

    // 编辑操作，先查询点击对象的id
    Map findOrderById(Integer id);

    // 通过订单id查询套餐id
    List<Integer> findSetmealIdsByOrderId(Integer id);

    // 新增预约
    Result addPhoneOrder(Map map) throws Exception;

    // 保存编辑后的数据
    void edit(Integer setmealId, Map map);

    // 删除预约
    void delete(Integer id);

    // 修改预约状态
    void statusEdit(Integer id);

    /**
     * 根据订单id，返回干预信息
     */
    Order findHealtMessageById(Integer id);

    /**
     * 修改就诊状态
     */
    void statusEdit(Integer orderStatusId, Integer orderId);

    /**
     * 已就诊列表
     */
    PageResult findLookedPage(Conditions conditions);

    List<Map> findCheckedOrderAndSetMeal(Integer memberId);

    /**
     * 用户取消预约（移动端）
     */
    Result cancel(Integer memberId, Integer orderId, String reason);

    /**
     * 用户改期（移动端）
     */
    Result reschedule(Integer memberId, Integer orderId, String newOrderDate, String appointmentSlot, String reason);

    /**
     * 查询订单详情（仅允许本人查看）
     */
    Map findDetailForMember(Integer memberId, Integer orderId);

    /**
     * 取消原因统计（后台运营/报表）
     */
    List<Map<String, Object>> cancelReasonStats(String startDate, String endDate, Integer limit, List<Integer> institutionIds);

    /**
     * 手动/定时触发未来 N 天 Redis 与 MySQL 号源库存对账及漂移自愈
     */
    StockReconcileReportDto reconcileBookingStock(int horizonDays);

    /**
     * 超时未确认预约单自动释放号源（幂等状态机保护）
     */
    Result cancelExpiredOrder(Integer orderId, Integer memberId);
}
