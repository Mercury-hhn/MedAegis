package com.healthboot.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.healthboot.constant.MessageConstant;
import com.healthboot.dao.MemberDao;
import com.healthboot.dao.OrderDao;
import com.healthboot.dao.SetmealDao;
import com.healthboot.entity.PageResult;
import com.healthboot.entity.QueryPageBean;
import com.healthboot.entity.Result;
import com.healthboot.pojo.Member;
import com.healthboot.pojo.Order;
import com.healthboot.security.PiiCryptoHelper;
import com.healthboot.service.MemberService;
import com.healthboot.utils.DateUtils;
import com.healthboot.utils.MD5Utils;
import org.apache.dubbo.config.annotation.Service;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.*;

@Service
public class MemberServiceImpl implements MemberService {
    @Autowired
    private MemberDao memberDao;
    @Autowired
    private SetmealDao setMealDao;
    @Autowired
    private OrderDao orderDao;

    ///根据手机号/邮箱查询会员（密文库优先走 HMAC-SHA256 盲索引，平滑兼容历史明文）
    @Override
    public Member findByEmail(String telephone) {
        if (telephone == null) {
            return null;
        }
        String phoneHash = PiiCryptoHelper.blindIndexIfConfigured(telephone);
        if (phoneHash != null) {
            Member byHash = memberDao.findByPhoneHash(phoneHash);
            if (byHash != null) {
                return byHash;
            }
        }
        return memberDao.findByEmail(telephone);
    }

    //新增会员
    @Override
    public void add(Member member) {
        if (member != null) {
            String password = member.getPassword();
            if (password != null) {
                //使用md5加密
                password = MD5Utils.md5(password);
                member.setPassword(password);
            }
            memberDao.add(member);
        }
    }

    @Override
    public List<Integer> findMemberCountByMonths(List<String> months) {
        List<Integer> list = new ArrayList<>();
        if (months != null && months.size() > 0) {
            for (String month : months) {
                month += ".31";
                Integer count = memberDao.findMemberCountBeforeDate(month);
                list.add(count);
            }
        }
        return list;
    }

    //分页查询
    @Override
    public PageResult findPage(QueryPageBean queryPageBean) {
        Integer pageSize = queryPageBean.getPageSize();
        Integer currentPage = queryPageBean.getCurrentPage();
        String queryString = queryPageBean.getQueryString();
        PageHelper.startPage(currentPage, pageSize);
        Page<Member> page = memberDao.findPage(queryString, queryPageBean.getInstitutionIds());
        List<String> namelist = memberDao.findHealthManager();
        for (Member member : page) {
            if (member.getBirthday() != null) {
                member.setAge(DateUtils.getAgeByBirth(member.getBirthday()));
            }
            if (member.getHealthmanager() == null) {
                member.setHealthmanager("此会员暂时未绑定健康管理师");
            }
            if ((!namelist.contains(member.getHealthmanager())) && (!member.getHealthmanager().equals("此会员暂时未绑定健康管理师"))) {
                member.setHealthmanager("管理师已失去权限,请更换");
            }
        }
        long total = page.getTotal();
        List<Member> result = page.getResult();
        return new PageResult(total, result);
    }

    @Override
    public List<Map<String, Object>> findHealthManager() {
        List<String> namelist = memberDao.findHealthManager();
        List<Map<String, Object>> list = new ArrayList<>();
        for (String name : namelist) {
            Map<String, Object> map = new HashMap<>();
            map.put("value", name);
            list.add(map);
        }
        return list;
    }

    @Override
    public void addMember(Member member) {
        String maxFileNumber = memberDao.findMaxFileNumber();
        member.setFileNumber(nextFileNumber(maxFileNumber));
        Date date = new Date();
        member.setRegTime(date);
        memberDao.addMember(member);
    }

    @Override
    public Member findMemberById(Integer memberId) {
        return memberDao.findMemberById(memberId);
    }

    @Override
    public void editMember(Member member) {
        memberDao.editMember(member);
    }

    @Override
    public Result deleteMember(Integer id) {
        List<Order> orders = orderDao.findOrderById(id);
        if (orders.size() == 0) {
            memberDao.deleteMember(id);
            return new Result(true, MessageConstant.DELETE_MEMBER_SUCCESS);
        } else {
            StringBuilder meassage = new StringBuilder();
            meassage.append("删除失败,此会员有预约:");
            List<String> setmeals = null;
            for (Order order : orders) {
                setmeals = setMealDao.findSetmealNameById(order.getSetmealId());
                if (order.getOrderType() != null) {
                    meassage.append(order.getOrderType() + ",");
                }
            }
            if (setmeals != null) {
                for (String setmeal : setmeals) {
                    meassage.append(setmeal + ",");
                }
            }
            return new Result(false, meassage.toString());
        }
    }

    @Override
    public List<String> findAllmessageById(Integer id) {
        List<Map<String, Object>> list = memberDao.findAllmessageById(id);
        Set<String> setmealSet = new HashSet<>();
        Set<String> checkgrouplSet = new HashSet<>();
        Set<String> checkitemsSet = new HashSet<>();
        Set<String> addressSet = new HashSet<>();

        for (Map<String, Object> map : list) {
            String setmeal = (String) map.get("setmeal");
            String checkgroup = (String) map.get("checkgroups");
            String checkitems = (String) map.get("checkitems");
            String address = (String) map.get("address");
            setmealSet.add(setmeal);
            checkgrouplSet.add(checkgroup);
            checkitemsSet.add(checkitems);
            addressSet.add(address);
        }
        List<String> list1 = new ArrayList<>();
        if (setmealSet.toString().equals("[]")) {
            list1.add("");
        } else {
            list1.add(setmealSet.toString().substring(1, setmealSet.toString().indexOf(']')));
        }
        if (checkgrouplSet.toString().equals("[]")) {
            list1.add("");
        } else {
            list1.add(checkgrouplSet.toString().substring(1, checkgrouplSet.toString().indexOf(']')));
        }
        if (checkitemsSet.toString().equals("[]")) {
            list1.add("");
        } else {
            list1.add(checkitemsSet.toString().substring(1, checkitemsSet.toString().indexOf(']')));
        }
        if (addressSet.toString().equals("[]")) {
            list1.add("");
        } else {
            list1.add(addressSet.toString().substring(1, addressSet.toString().indexOf(']')));
        }
        return list1;
    }

    @Override
    public Member findByEmailAndPwd(String email, String md5_password) {
        Member byPlain = memberDao.findByEmailAndPwd(email, md5_password);
        if (byPlain != null) {
            return byPlain;
        }
        String phoneHash = PiiCryptoHelper.blindIndexIfConfigured(email);
        if (phoneHash != null) {
            return memberDao.findByPhoneHashAndPwd(phoneHash, md5_password);
        }
        return null;
    }

    @Override
    public void editEmail(Member member) {
        memberDao.editMember(member);
    }

    @Override
    public void editPhoneNumber(Member member) {
        memberDao.editMember(member);
    }

    @Override
    public void editPassword(Member member) {
        memberDao.editMember(member);
    }

    private String nextFileNumber(String current) {
        if (current == null) {
            return "1";
        }
        String value = current.trim();
        if (value.isEmpty()) {
            return "1";
        }
        int split = value.length();
        while (split > 0 && Character.isDigit(value.charAt(split - 1))) {
            split--;
        }
        String prefix = value.substring(0, split);
        String suffix = value.substring(split);
        if (suffix.isEmpty()) {
            return value + "1";
        }
        int width = suffix.length();
        long next = Long.parseLong(suffix) + 1L;
        String format = "%0" + width + "d";
        return prefix + String.format(format, next);
    }
}
