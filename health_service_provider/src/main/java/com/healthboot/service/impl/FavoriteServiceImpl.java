package com.healthboot.service.impl;

import com.healthboot.dao.FavoriteDao;
import com.healthboot.pojo.FavoriteSetmeal;
import com.healthboot.service.FavoriteService;
import org.apache.dubbo.config.annotation.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service(interfaceClass = FavoriteService.class)
@Transactional
public class FavoriteServiceImpl implements FavoriteService {

    @Autowired
    private FavoriteDao favoriteDao;

    @Override
    public boolean toggle(Integer memberId, Integer setmealId) {
        if (memberId == null || setmealId == null) {
            throw new IllegalArgumentException("memberId and setmealId are required");
        }
        FavoriteSetmeal existed = favoriteDao.findByMemberAndSetmeal(memberId, setmealId);
        if (existed != null) {
            favoriteDao.delete(memberId, setmealId);
            return false;
        }
        FavoriteSetmeal favorite = new FavoriteSetmeal();
        favorite.setMemberId(memberId);
        favorite.setSetmealId(setmealId);
        favoriteDao.add(favorite);
        return true;
    }

    @Override
    public boolean isFavorite(Integer memberId, Integer setmealId) {
        if (memberId == null || setmealId == null) {
            return false;
        }
        return favoriteDao.findByMemberAndSetmeal(memberId, setmealId) != null;
    }

    @Override
    public List<Map<String, Object>> listByMember(Integer memberId) {
        if (memberId == null) {
            throw new IllegalArgumentException("memberId is required");
        }
        return favoriteDao.listByMember(memberId);
    }

    @Override
    public List<Map<String, Object>> statTopSetmeal(Integer limit) {
        List<Map<String, Object>> data = favoriteDao.statTopSetmeal();
        if (limit == null || limit <= 0 || data.size() <= limit) {
            return data;
        }
        return data.subList(0, limit);
    }

    @Override
    public List<Map<String, Object>> recommendByMember(Integer memberId, Integer limit) {
        if (memberId == null) {
            throw new IllegalArgumentException("memberId is required");
        }
        int topN = (limit == null || limit <= 0) ? 5 : limit;

        List<Map<String, Object>> recommend = favoriteDao.listRecommendCandidates(memberId, topN);
        if (recommend != null && !recommend.isEmpty()) {
            return recommend;
        }

        List<Map<String, Object>> top = favoriteDao.statTopSetmeal();
        if (top == null || top.isEmpty()) {
            return new ArrayList<>();
        }
        List<Integer> favoriteSetmealIds = favoriteDao.listFavoriteSetmealIds(memberId);
        Set<Integer> favoriteSet = new HashSet<>(favoriteSetmealIds);

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> item : top) {
            Object setmealIdObj = item.get("setmealId");
            if (setmealIdObj == null) {
                continue;
            }
            Integer setmealId = Integer.valueOf(String.valueOf(setmealIdObj));
            if (favoriteSet.contains(setmealId)) {
                continue;
            }
            result.add(item);
            if (result.size() >= topN) {
                break;
            }
        }
        return result;
    }
}
