package com.healthboot.dao;

import com.github.pagehelper.Page;
import com.healthboot.pojo.Setmeal;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Map;

@Mapper
public interface SetmealDao {
    //新增套餐
    void addSetmeal(Setmeal setmeal);
    //新增关联关系
    void setSetmealIdAndCheckGroupId(Map map);
    //分页查询
    Page<Setmeal> selectByCondition(String queryString);
    //查询所有套餐
    List<Setmeal> findAll();
    //关键词搜索套餐（name/code/helpCode/remark）
    List<Setmeal> findAllByKeyword(String keyword);
    //根据id查询
    Setmeal findById(int id);
    //查询套餐预约占比
    List<Map<String, Object>> findSetmealCount();
    //根据套餐Id查询检查组id
    List<String> findCheckGroupIdsBySetMealId(String setMealId);
    //修改套餐
    void editSetmeal(Setmeal setmeal);
    //根据SetmealID删除关联关系
    void deleteSetmealAndCheckgroup(Integer setmealId);
    //根据id删除套餐
    void deleteSetmealById(Integer setMealId);
    //不带分页的查询所有
    List<Setmeal> findAllSetmeal();
    //查询套餐名称
    List<String> findSetmealNameById(Integer setmealId);
}
