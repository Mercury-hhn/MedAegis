package com.healthboot.service;

import com.healthboot.entity.PageResult;
import com.healthboot.entity.QueryPageBean;

public interface BookingService {
    //分页查询
    PageResult findPage(QueryPageBean queryPageBean);

}
