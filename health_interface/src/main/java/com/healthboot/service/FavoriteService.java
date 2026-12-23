package com.healthboot.service;

import java.util.List;
import java.util.Map;

public interface FavoriteService {
    boolean toggle(Integer memberId, Integer setmealId);

    boolean isFavorite(Integer memberId, Integer setmealId);

    List<Map<String, Object>> listByMember(Integer memberId);

    List<Map<String, Object>> statTopSetmeal(Integer limit);

    List<Map<String, Object>> recommendByMember(Integer memberId, Integer limit);
}
