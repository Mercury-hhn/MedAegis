package com.healthboot.dao;


import com.healthboot.pojo.OrderSetting;
import org.apache.ibatis.annotations.Mapper;

import java.util.Date;
import java.util.List;
import java.util.Map;

@Mapper
public interface OrderSettingDao {
    //查询日期是否存在
    OrderSetting findCountByOrderDate(String orderDate);
    //添加预约设置数据
    void add(OrderSetting orderSetting);
    //根据日期修改可预约人数
    void undate(OrderSetting orderSetting);
    //根据月份查询预约数据
    List<OrderSetting> getOrderSettingByMonth(Map<String, String> map);
    //根据日期查询预约设置
    OrderSetting findByOrderDate(Date date);
    //按日期区间查询预约设置（用于定时库存对账）
    List<OrderSetting> findByDateRange(@org.apache.ibatis.annotations.Param("startDate") Date startDate,
                                       @org.apache.ibatis.annotations.Param("endDate") Date endDate);
    //根据日期修稿已预约人数
    void editReservationsByOrderDate(OrderSetting orderSetting);

    /**
     * 原子增加已预约人数（仅当 reservations < number）。
     *
     * @return 影响行数（1=成功占用名额，0=已满/不可预约）
     */
    int incReservationsByOrderDate(Date date);

    /**
     * 原子减少已预约人数（不小于 0）。
     *
     * @return 影响行数
     */
    int decReservationsByOrderDate(Date date);
}
