package com.healthboot.controller;


import org.apache.dubbo.config.annotation.Reference;
import com.healthboot.constant.MessageConstant;
import com.healthboot.entity.PageResult;
import com.healthboot.entity.QueryPageBean;
import com.healthboot.entity.Result;
import com.healthboot.pojo.Member;
import com.healthboot.pojo.Order;
import com.healthboot.security.InstitutionScopeHelper;
import com.healthboot.service.MemberService;
import com.healthboot.service.OrderService;
import com.healthboot.service.UserService;
import com.healthboot.utils.DateUtils;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;


@RestController
@RequestMapping("/member")
public class MemberController {
    private static final String MEMBER_TEMPLATE_PATH = "static/template/member.xlsx";

    @Reference
    private MemberService memberService;

    @Reference
    private OrderService orderService;

    @Reference
    private UserService userService;

    @Autowired
    private InstitutionScopeHelper institutionScopeHelper;

    /**
     * 分页查询
     *
     * @param queryPageBean
     * @return
     */
    @RequestMapping("/findPage")
    public PageResult findPage(@RequestBody QueryPageBean queryPageBean) {
        if (queryPageBean != null) {
            queryPageBean.setInstitutionIds(institutionScopeHelper.getAllowedInstitutionIdsOrNull());
        }
        return memberService.findPage(queryPageBean);
    }

    /**
     * 查询健康管理师
     *
     * @return
     */
    @RequestMapping("/findHealthManager")
    public Result findHealthManager() {
        try {
            List<Map<String, Object>> list = memberService.findHealthManager();
            List<Integer> allowedInstitutionIds = institutionScopeHelper.getAllowedInstitutionIdsOrNull();
            if (allowedInstitutionIds != null) {
                List<Map<String, Object>> filtered = new ArrayList<>();
                for (Map<String, Object> item : list) {
                    if (item == null) {
                        continue;
                    }
                    String username = item.get("value") == null ? null : String.valueOf(item.get("value")).trim();
                    if (username == null || username.isEmpty()) {
                        continue;
                    }
                    try {
                        com.healthboot.pojo.User u = userService.findByUsername(username);
                        if (u == null || u.getId() == null) {
                            continue;
                        }
                        List<Integer> ins = userService.findInstitutionIdsByUserId(u.getId());
                        if (hasIntersection(allowedInstitutionIds, ins)) {
                            filtered.add(item);
                        }
                    } catch (Exception ignored) {
                    }
                }
                list = filtered;
            }
            return new Result(true, MessageConstant.GET_USER_SUCCESS, list);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.GET_USER_FAIL);
        }
    }

    /**
     * 添加会员 注意传输数据类型
     *
     * @return
     */
    @RequestMapping("/addMember")
    public Result addMember(@RequestBody Member member) {
        //调用添加
        try {
            memberService.addMember(member);
            return new Result(true, MessageConstant.ADD_MEMBER_SUCCESS);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.ADD_MEMBER_FAIL);
        }
    }


    /**
     * 根据id查询会员信息并回显
     *
     * @param memberId
     * @return
     */
    @RequestMapping("/findMemberById")
    public Result findMemberById(Integer memberId) {
        if (!isMemberAccessible(memberId)) {
            return new Result(false, "无权限访问该机构数据");
        }
        try {
            Member member = memberService.findMemberById(memberId);
            return new Result(true, MessageConstant.GET_MEMBER_SUCCESS, member);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.GET_MEMBER_FAIL);
        }
    }

    /**
     * 修改会员信息
     *
     * @param member
     * @return
     */
    @RequestMapping("/editMember")
    public Result editMember(@RequestBody Member member) {
        Integer memberId = member == null ? null : member.getId();
        if (!isMemberAccessible(memberId)) {
            return new Result(false, "无权限访问该机构数据");
        }
        try {
            memberService.editMember(member);
            return new Result(true, MessageConstant.EDIT_MEMBER_SUCCESS);
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.EDIT_MEMBER_FAIL);
        }


    }

    /**
     * 根据id删除会员
     *
     * @param id
     * @return
     */
    @RequestMapping("/deleteMember")
    public Result deleteMember(Integer id) {
        if (!isMemberAccessible(id)) {
            return new Result(false, "无权限访问该机构数据");
        }
        try {
            Result result = memberService.deleteMember(id);
            return result;
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.DELETE_MEMBER_FAIL);
        }

    }

    @RequestMapping("/exportExcel")
    public Result exportBusinessReport(HttpServletRequest request, HttpServletResponse response) {
        HttpSession session = request.getSession(false);
        List<Member> members = session == null ? null : (List<Member>) session.getAttribute("member");
        if (members == null || members.isEmpty()) {
            return new Result(false, "请先选择需要导出的会员");
        }
        for (Member m : members) {
            if (m == null) {
                continue;
            }
            if (!isMemberAccessible(m.getId())) {
                return new Result(false, "无权限导出该机构数据");
            }
        }
        //表格行的计数
        int eEell = 1;
        try (XSSFWorkbook workbook = loadMemberWorkbook()) {
            XSSFSheet sheet = workbook.getSheetAt(0);
            for (Member member : members) {
                //根据会员id查询所有关联信息

                List<String> list = memberService.findAllmessageById(member.getId());
                if (list != null && list.size() >= 4) {
                    //取出集合的元素
                    String setmeal = list.get(0);
                    String checkgroups = list.get(1);
                    String checkitems = list.get(2);
                    String address = list.get(3);

                    //取出member中元素
                    //获取每行数据
                    String fileNumber = member.getFileNumber();
                    String name = member.getName();
                    String sex = member.getSex();
                    if ("1".equals(sex)) {
                        sex = "男";
                    } else if ("2".equals(sex)) {
                        sex = "女";
                    } else {
                        sex = "未知";
                    }
                    String age = member.getAge() == null ? "" : String.valueOf(member.getAge());
                    String Healthmanager = member.getHealthmanager();
                    String regTime = DateUtils.parseDate2String(member.getRegTime());
                    String phoneNumber = member.getPhoneNumber();
                    //创建单元行
                    sheet.createRow(eEell);
                    //拿取行号
                    XSSFRow row = sheet.getRow(eEell);
                    //行加一 为下次写入做准备
                    eEell++;
                    for (int i = 0; i < 11; i++) {
                        //在当前行创建单元格
                        row.createCell(i);
                    }
                    //获取单元格 写入数据
                    row.getCell(0).setCellValue(fileNumber);
                    row.getCell(1).setCellValue(name);
                    row.getCell(2).setCellValue(sex);
                    row.getCell(3).setCellValue(age);
                    row.getCell(4).setCellValue(Healthmanager);
                    row.getCell(5).setCellValue(regTime);
                    row.getCell(6).setCellValue(phoneNumber);
                    row.getCell(7).setCellValue(setmeal);
                    row.getCell(8).setCellValue(address);
                    row.getCell(9).setCellValue(checkgroups);
                    row.getCell(10).setCellValue(checkitems);
                }

            }
            try (ServletOutputStream out = response.getOutputStream()) {
                response.setContentType("application/vnd.ms-excel");
                response.setHeader("content-Disposition", "attachment;filename=member.xlsx");
                workbook.write(out);
                out.flush();
            }
            return null;
        } catch (Exception e) {
            e.printStackTrace();
            return new Result(false, MessageConstant.GET_BUSINESS_REPORT_FAIL, null);
        }


    }


    /**
     * 将数据存入seioss域中
     *
     * @param request
     * @param list
     * @return
     */
    @RequestMapping("/findMemberByIds")
    public Result findMemberByIds(HttpServletRequest request, @RequestBody List<Member> list) {
        if (list != null) {
            for (Member m : list) {
                if (m == null) {
                    continue;
                }
                if (!isMemberAccessible(m.getId())) {
                    return new Result(false, "无权限访问该机构数据");
                }
            }
        }
        request.getSession().setAttribute("member", list);
        return new Result(true, "成功");
    }

    private boolean isMemberAccessible(Integer memberId) {
        List<Integer> allowedInstitutionIds = institutionScopeHelper.getAllowedInstitutionIdsOrNull();
        if (allowedInstitutionIds == null) {
            return true;
        }
        if (memberId == null) {
            return false;
        }
        if (allowedInstitutionIds.isEmpty()) {
            return false;
        }
        try {
            List<Order> orders = orderService.findByMemberIdWithCondition(memberId);
            if (orders == null || orders.isEmpty()) {
                return false;
            }
            for (Order o : orders) {
                if (o != null && o.getAddress_id() != null && allowedInstitutionIds.contains(o.getAddress_id())) {
                    return true;
                }
            }
            return false;
        } catch (Exception ignored) {
            return false;
        }
    }

    private boolean hasIntersection(List<Integer> a, List<Integer> b) {
        if (a == null || b == null || a.isEmpty() || b.isEmpty()) {
            return false;
        }
        for (Integer x : b) {
            if (x != null && a.contains(x)) {
                return true;
            }
        }
        return false;
    }

    private XSSFWorkbook loadMemberWorkbook() throws IOException {
        ClassPathResource templateResource = new ClassPathResource(MEMBER_TEMPLATE_PATH);
        if (templateResource.exists()) {
            try (InputStream inputStream = templateResource.getInputStream()) {
                return new XSSFWorkbook(inputStream);
            }
        }
        return createDefaultMemberWorkbook();
    }

    private XSSFWorkbook createDefaultMemberWorkbook() {
        XSSFWorkbook workbook = new XSSFWorkbook();
        XSSFSheet sheet = workbook.createSheet("member");
        XSSFRow headerRow = sheet.createRow(0);
        String[] headers = {"档案号", "姓名", "性别", "年龄", "健康管理师", "注册时间", "手机号", "套餐", "机构", "检查组", "检查项"};
        for (int i = 0; i < headers.length; i++) {
            headerRow.createCell(i).setCellValue(headers[i]);
        }
        return workbook;
    }
}
