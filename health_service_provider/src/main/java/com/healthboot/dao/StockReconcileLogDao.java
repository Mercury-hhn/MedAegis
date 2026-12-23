package com.healthboot.dao;

import com.healthboot.pojo.StockReconcileLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface StockReconcileLogDao {

    int insert(StockReconcileLog log);

    List<StockReconcileLog> findRecent(@Param("limit") int limit);
}
