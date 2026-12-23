package com.healthboot.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserInstitutionDao {

    List<Integer> findAddressIdsByUserId(@Param("userId") Integer userId);

    int deleteByUserId(@Param("userId") Integer userId);

    int insert(@Param("userId") Integer userId, @Param("addressId") Integer addressId);
}
