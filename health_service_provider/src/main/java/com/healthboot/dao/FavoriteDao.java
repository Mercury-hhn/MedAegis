package com.healthboot.dao;

import com.healthboot.pojo.FavoriteSetmeal;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface FavoriteDao {
    FavoriteSetmeal findByMemberAndSetmeal(@Param("memberId") Integer memberId, @Param("setmealId") Integer setmealId);

    void add(FavoriteSetmeal favoriteSetmeal);

    void delete(@Param("memberId") Integer memberId, @Param("setmealId") Integer setmealId);

    List<Map<String, Object>> listByMember(@Param("memberId") Integer memberId);

    List<Map<String, Object>> statTopSetmeal();

    List<Integer> listFavoriteSetmealIds(@Param("memberId") Integer memberId);

    List<Map<String, Object>> listRecommendCandidates(@Param("memberId") Integer memberId, @Param("limit") Integer limit);
}
