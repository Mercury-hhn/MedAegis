package com.healthboot.dao;

import com.github.pagehelper.Page;
import com.healthboot.pojo.Order;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Map;

@Mapper
public interface OrderDao {
    void add(Order order);

    int updateAppointmentMeta(@Param("orderId") Integer orderId,
                              @Param("appointmentSlot") String appointmentSlot,
                              @Param("appointmentCode") String appointmentCode);

    List<Order> findByCondition(Order order);

    int countActiveOrders(@Param("memberId") Integer memberId,
                          @Param("orderDate") Date orderDate,
                          @Param("setmealId") Integer setmealId);

    int countActiveOrdersByDate(@Param("orderDate") Date orderDate);

    List<Map<String, Object>> countSlotReservations(@Param("orderDate") Date orderDate);

    Map findById4Detail(Integer id);

    Integer findOrderCountByDate(String date);

    Integer findOrderCountAfterDate(String date);

    Integer findVisitsCountByDate(String date);

    Integer findVisitsCountAfterDate(String date);

    List<Map> findHotSetmeal();

    List<Order> findByMemberIdWithCondition(Integer memberId);


    List<Order> findOrderById(Integer id);

    List<Map> findAll4OrderAndSetmeal(Integer memberId);

    List<Map> findSetmealByIdAndDate(@Param("memberId") Integer memberId, @Param("startDate") String startDate, @Param("endDate") String endDate, @Param("setmealName") String setmealName);

    List<Map> findSetmealByIdAndDateWithoutName(@Param("memberId") Integer memberId, @Param("startDate") String startDate, @Param("endDate") String endDate);

    Map findAllDataByOrderId(Integer orderId);

    //分页查询
    Page findByPageAndCondition(@Param("queryString") String queryString,
                               @Param("startDate") Date startDate,
                               @Param("endDate") Date endDate,
                               @Param("queryOrderStatus") String queryOrderStatus,
                               @Param("queryOrderType") String queryOrderType,
                               @Param("institutionIds") List<Integer> institutionIds);

    //编辑操作，先查询点击对象的id
    Map findOrderById1(@Param("id") Integer id);

    //通过订单id查询套餐id
    List<Integer> findSetmealIdsByOrderId(Integer id);

    //删除预约
    void delete(Integer id);

    //编辑预约
    void update(Order order);

    //查询就诊状态
    Order findOrderStatesById(Integer id);

    //改为未到诊
    void editStatus(Integer id);

    //改为已到诊
    void editStatusTo(Integer id);


    Order findHealtMessageById(Integer id);

    void update1(@Param("orderStatus") String orderStatus, @Param("id") Integer orderId);

    Page findLookedPage(@Param("queryString") String queryString,
                        @Param("startDate") Date startDate,
                        @Param("endDate") Date endDate,
                        @Param("queryOrderStatus") String queryOrderStatus,
                        @Param("queryOrderType") String queryOrderType,
                        @Param("institutionIds") List<Integer> institutionIds);

    List<Map> findCheckedOrderAndSetMeal(Integer memberId);

    Order findByIdForMember(@Param("orderId") Integer orderId, @Param("memberId") Integer memberId);

    int cancelById(@Param("orderId") Integer orderId,
                   @Param("cancelTime") Date cancelTime,
                   @Param("cancelReason") String cancelReason);

    int rescheduleById(@Param("orderId") Integer orderId,
                       @Param("memberId") Integer memberId,
                       @Param("newOrderDate") Date newOrderDate,
                       @Param("reason") String reason);

    Map findDetailForMember(@Param("memberId") Integer memberId, @Param("orderId") Integer orderId);

    List<Order> findUpcomingOrdersForReminder(@Param("memberId") Integer memberId,
                                              @Param("orderDate") Date orderDate);

    List<Map<String, Object>> countCancelReasonStats(@Param("startDate") String startDate,
                                                     @Param("endDate") String endDate,
                                                     @Param("limit") Integer limit,
                                                     @Param("institutionIds") List<Integer> institutionIds);
}
