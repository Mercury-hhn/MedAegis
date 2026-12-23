package com.healthboot.dao;

import com.healthboot.pojo.Order;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Map;

@Mapper
public interface AdviceDao {
    //干预信息的添加（根据预约表id 添加建议、饮食、 运动、 管理师）
    void update(Order order);

    /**
     * 建议审核列表（后台）
     */
    List<Map<String, Object>> listForAudit(@Param("status") String status,
                                          @Param("startDate") String startDate,
                                          @Param("endDate") String endDate,
                                          @Param("keyword") String keyword);

    /**
     * 更新建议审核状态
     */
    int updateSuggestionAudit(@Param("orderId") Integer orderId,
                              @Param("status") String status,
                              @Param("auditor") String auditor,
                              @Param("auditTime") Date auditTime,
                              @Param("remark") String remark);
}
