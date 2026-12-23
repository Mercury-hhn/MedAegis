package com.healthboot.service.impl;

import org.apache.dubbo.config.annotation.Service;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.healthboot.dao.PeopleClassDao;
import com.healthboot.dto.PeopleClassView;
import com.healthboot.entity.PageResult;
import com.healthboot.entity.QueryPageBean;
import com.healthboot.pojo.PeopleClass;
import com.healthboot.service.PeopleClassService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@Service(interfaceClass = PeopleClassService.class)
@Transactional
public class PeopleClassServiceImpl implements PeopleClassService {
    @Autowired
    private PeopleClassDao peopleClassDao;

    @Override
    public PageResult findPage(QueryPageBean queryPageBean) {
        Integer currentPage = queryPageBean.getCurrentPage();
        Integer pageSize = queryPageBean.getPageSize();
        String queryString = queryPageBean.getQueryString();
        PageHelper.startPage(currentPage, pageSize);
        Page<PeopleClassView> page = peopleClassDao.selectViewByCondition(queryString);
        List<PeopleClassView> rows = page.getResult().stream().map(this::fillDefaultValues).collect(Collectors.toList());
        return new PageResult(page.getTotal(), rows);
    }

    @Override
    public PeopleClassView findViewByMemberId(Integer memberId) {
        if (memberId == null) {
            return null;
        }
        PeopleClassView view = peopleClassDao.selectViewByMemberId(memberId);
        if (view == null) {
            return null;
        }
        return fillDefaultValues(view);
    }

    @Override
    public void saveOrUpdate(PeopleClass peopleClass) {
        if (peopleClass == null || peopleClass.getMemberId() == null) {
            throw new IllegalArgumentException("memberId must not be null");
        }
        if (!StringUtils.hasText(peopleClass.getStatue())) {
            peopleClass.setStatue("1");
        }
        if (!StringUtils.hasText(peopleClass.getPeople())) {
            peopleClass.setPeople("");
        }
        if (!StringUtils.hasText(peopleClass.getHealthManager())) {
            peopleClass.setHealthManager("");
        }
        if (!StringUtils.hasText(peopleClass.getRemark())) {
            peopleClass.setRemark("");
        }
        peopleClass.setUpdatedTime(new Date());
        if (!StringUtils.hasText(peopleClass.getUpdatedBy())) {
            peopleClass.setUpdatedBy("system");
        }
        PeopleClass existed = peopleClassDao.selectByMemberId(peopleClass.getMemberId());
        if (existed == null) {
            peopleClassDao.insert(peopleClass);
        } else {
            peopleClassDao.update(peopleClass);
        }
    }

    @Override
    public void deleteByMemberId(Integer memberId) {
        if (memberId == null) {
            return;
        }
        peopleClassDao.deleteByMemberId(memberId);
    }

    private PeopleClassView fillDefaultValues(PeopleClassView view) {
        if (view == null) {
            return null;
        }
        if (!StringUtils.hasText(view.getStatue())) {
            view.setStatue("1");
        }
        if (!StringUtils.hasText(view.getPeople())) {
            view.setPeople("");
        }
        if (!StringUtils.hasText(view.getHealthManager())) {
            view.setHealthManager("");
        }
        if (!StringUtils.hasText(view.getRemark())) {
            view.setRemark("");
        }
        return view;
    }
}
