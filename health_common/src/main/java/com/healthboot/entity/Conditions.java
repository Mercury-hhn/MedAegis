package com.healthboot.entity;

import java.util.Date;
import java.util.List;

public class Conditions extends QueryPageBean {
    private Date[] queryDate;
    private String queryOrderType;
    private String queryOrderStatus;

    /**
     * 机构数据隔离：允许访问的机构ID列表（t_address.id）。
     * 后端在接收请求后注入；前端一般不直接传。
     */
    private List<Integer> institutionIds;

    public Date[] getQueryDate() {
        return queryDate;
    }

    public void setQueryDate(Date[] queryDate) {
        this.queryDate = queryDate;
    }

    public String getQueryOrderType() {
        return queryOrderType;
    }

    public void setQueryOrderType(String queryOrderType) {
        this.queryOrderType = queryOrderType;
    }

    public String getQueryOrderStatus() {
        return queryOrderStatus;
    }

    public void setQueryOrderStatus(String queryOrderStatus) {
        this.queryOrderStatus = queryOrderStatus;
    }

    public List<Integer> getInstitutionIds() {
        return institutionIds;
    }

    public void setInstitutionIds(List<Integer> institutionIds) {
        this.institutionIds = institutionIds;
    }
}
