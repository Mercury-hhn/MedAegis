package com.healthboot.service.impl;

import org.apache.dubbo.config.annotation.Service;
import com.healthboot.dao.MemberDao;
import com.healthboot.dao.OrderDao;
import com.healthboot.dao.ReportDao;
import com.healthboot.dao.HealthReportItemDao;
import com.healthboot.dao.MemberMessageDao;
import com.healthboot.dao.FollowupTaskDao;
import com.healthboot.dao.HealthReportAuditDao;
import com.healthboot.dao.HealthReportAccessLogDao;
import com.healthboot.pojo.HealthReport;
import com.healthboot.pojo.HealthReportItem;
import com.healthboot.pojo.HealthReportVersion;
import com.healthboot.pojo.MemberMessage;
import com.healthboot.pojo.Member;
import com.healthboot.pojo.Order;
import com.healthboot.pojo.FollowupTask;
import com.healthboot.pojo.HealthReportAudit;
import com.healthboot.pojo.HealthReportAccessLog;
import com.healthboot.service.ReportService;
import com.healthboot.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.*;

@Service(interfaceClass = ReportService.class)
@Transactional
public class ReportServiceImpl implements ReportService {
    @Autowired
    private ReportDao reportDao;

    @Autowired
    private HealthReportItemDao healthReportItemDao;

    @Autowired
    private MemberDao memberDao;

    @Autowired
    private OrderDao orderDao;

    @Autowired(required = false)
    private MemberMessageDao memberMessageDao;

    @Autowired(required = false)
    private FollowupTaskDao followupTaskDao;

    @Autowired(required = false)
    private HealthReportAuditDao healthReportAuditDao;

    @Autowired(required = false)
    private HealthReportAccessLogDao healthReportAccessLogDao;

    @Autowired(required = false)
    private NotificationSender notificationSender;

    public List<Integer> findOrderByMonth(List<String> yearAndMonth) throws Exception {
        if (yearAndMonth != null && yearAndMonth.size() > 0) {
            List<Integer> countList = new ArrayList<>();

            for (String year_month : yearAndMonth) {
                //把年份，月份进行格式化并设置成本月的31号
                String formatYearMonth = year_month + ".31";
                //把年月日(每月的31号)转换成Date格式
                Date string2Date = DateUtils.parseString2Date(formatYearMonth, "yyyy.MM.dd");
                //把年月日(每月的31号)转换成string yyyy-MM-dd
                String date2String = DateUtils.parseDate2String(string2Date, "yyyy-MM-dd");
                //把查询到的结果封装进集合中返回
                Integer orderCount = reportDao.findOrderByMonth(date2String);
                Integer arriveCount = reportDao.findArriveByMonth(date2String);
                countList.add(orderCount);
                countList.add(arriveCount);
            }
            return countList;
        }
        return null;
    }

    public List<Integer> findArriveByMonth(List<String> yearAndMonth) throws Exception {
        if (yearAndMonth != null && yearAndMonth.size() > 0) {
            List<Integer> countList1=new ArrayList<>();

            for (String year_month : yearAndMonth) {
                //把年份，月份进行格式化并设置成本月的31号
                String formatYearMonth = year_month + ".31";
                //把年月日(每月的31号)转换成Date格式
                Date string2Date = DateUtils.parseString2Date(formatYearMonth,"yyyy.MM.dd");
                //把年月日(每月的31号)转换成string yyyy-MM-dd
                String date2String = DateUtils.parseDate2String(string2Date, "yyyy-MM-dd");
                //把查询到的结果封装进集合中返回
                Integer arriveCount=reportDao.findArriveByMonth(date2String);
                countList1.add(arriveCount);
            }
            return countList1;
        }
        return null;
    }



    /**
     * 查询已预约的套餐的名称和对应的已预约的套餐的金额
     * @return
     */
    public List<Map> findSetmealMoney() {
        return reportDao.findSetmealMoney();
    }

    @Override
    public Map<String, Object> getMemberAgeReport() {
        return getMemberAgeReport(null);
    }

    @Override
    public Map<String, Object> getMemberAgeReport(List<Integer> institutionIds) {
        List<Member> lists = reportDao.findMembersForStats(institutionIds);
        List<Integer> ages = new ArrayList<>();
        Map<String, Object> result = new HashMap<>();
        int a = 0, b = 0, c = 0, d = 0, e = 0, f = 0;
        if (lists != null) {
            for (Member member : lists) {
                if (member == null) {
                    continue;
                }
                Date birthday = member.getBirthday();
                int age = getAgeByBirth(birthday);
                if (age >= 0 && age <= 6) {
                    a++;
                } else if (age <= 12) {
                    b++;
                } else if (age <= 17) {
                    c++;
                } else if (age <= 45) {
                    d++;
                } else if (age <= 69) {
                    e++;
                } else if (age > 69) {
                    f++;
                }
            }
        }
        ages.add(a);
        ages.add(b);
        ages.add(c);
        ages.add(d);
        ages.add(e);
        ages.add(f);
        List<String> name = new ArrayList<>();
        name.add("婴幼儿");
        name.add("少儿");
        name.add("青少年");
        name.add("青年");
        name.add("中年");
        name.add("老年");
        result.put("memberAgeName", name);
        result.put("memberAgeCount", ages);
        return result;
    }


    private Map<String, Object> buildPieEntry(String name, long value) {
        Map<String, Object> entry = new HashMap<>();
        entry.put("name", name);
        entry.put("value", value);
        return entry;
    }

    private static int getAgeByBirth(Date birthday) {
        if (birthday == null) {
            return -1;
        }
        int age = 0;
        Calendar cal = Calendar.getInstance();
        if (cal.before(birthday)) { //出生日期晚于当前时间，无法计算
            return -1;
        }
        int yearNow = cal.get(Calendar.YEAR);  //当前年份
        int monthNow = cal.get(Calendar.MONTH);  //当前月份
        int dayOfMonthNow = cal.get(Calendar.DAY_OF_MONTH); //当前日期
        cal.setTime(birthday);
        int yearBirth = cal.get(Calendar.YEAR);
        int monthBirth = cal.get(Calendar.MONTH);
        int dayOfMonthBirth = cal.get(Calendar.DAY_OF_MONTH);
        age = yearNow - yearBirth;   //计算整岁数
        if (monthNow <= monthBirth) {
            if (monthNow == monthBirth) {
                if (dayOfMonthNow < dayOfMonthBirth) age--;//当前日期在生日之前，年龄减一
            } else {
                age--;//当前月份在生日之前，年龄减一
            }
        }
        return age;
    }

    @Override
    public Map<String, Object> getPersonCount() {
        return getPersonCount(null);
    }

    @Override
    public Map<String, Object> getPersonCount(List<Integer> institutionIds) {
        List<Member> members = reportDao.findMembersForStats(institutionIds);
        long male = 0;
        long female = 0;
        long unknown = 0;
        if (members != null) {
            for (Member member : members) {
                if (member == null) {
                    continue;
                }
                String sex = member.getSex();
                if ("1".equals(sex) || "男".equals(sex) || "男士".equals(sex) || "M".equalsIgnoreCase(String.valueOf(sex))) {
                    male++;
                } else if ("2".equals(sex) || "女".equals(sex) || "女士".equals(sex) || "F".equalsIgnoreCase(String.valueOf(sex))) {
                    female++;
                } else {
                    unknown++;
                }
            }
        }
        List<String> personNames = new ArrayList<>();
        personNames.add("男性");
        personNames.add("女性");
        personNames.add("未知");
        List<Map<String, Object>> personCount = new ArrayList<>();
        personCount.add(buildPieEntry("男性", male));
        personCount.add(buildPieEntry("女性", female));
        personCount.add(buildPieEntry("未知", unknown));
        Map<String, Object> result = new HashMap<>();
        result.put("personNames", personNames);
        result.put("personCount", personCount);
        return result;
    }

    @Override
    public List<Integer> findMemberCountByMonths(List<String> months, List<Integer> institutionIds) {
        List<Integer> list = new ArrayList<>();
        if (months != null && months.size() > 0) {
            for (String month : months) {
                try {
                    Date monthEnd = DateUtils.parseString2Date(month + ".31", "yyyy.MM.dd");
                    String target = DateUtils.parseDate2String(monthEnd, "yyyy-MM-dd");
                    Integer count = reportDao.findMemberCountBeforeDateWithScope(target, institutionIds);
                    list.add(defaultZero(count));
                } catch (Exception e) {
                    list.add(0);
                }
            }
        }
        return list;
    }

    @Override
    public List<Map<String, Object>> findSetmealCount(List<Integer> institutionIds) {
        List<Map<String, Object>> data = reportDao.findSetmealCountWithScope(institutionIds);
        return data == null ? Collections.<Map<String, Object>>emptyList() : data;
    }

    @Override
    public Map<String, Object> getBusinessReportData() throws Exception {
        return getBusinessReportData(null);
    }

    @Override
    public Map<String, Object> getBusinessReportData(List<Integer> institutionIds) throws Exception {
        //获得本周一的日期，中国是以周一算起
        Date now = new Date();
        Date thisWeekMonday = DateUtils.getThisWeekMonday(now);
        //转换成数据库中存储的时间格式，方便查询
        String thisWeekMondayString = DateUtils.parseDate2String(thisWeekMonday, "yyyy-MM-dd");

        //获得本月的第一天
        Date firstDay4ThisMonth = DateUtils.getFirstDay4ThisMonth();
        //转换成数据库中存储的时间格式，方便查询
        String firstDay4ThisMonthString = DateUtils.parseDate2String(firstDay4ThisMonth, "yyyy-MM-dd");
        String todayString = DateUtils.parseDate2String(now, "yyyy-MM-dd");

        //总会员数
        Integer totalMember = defaultZero(reportDao.findMemberTotalCountWithScope(institutionIds));
        //(当天)新增会员数
        Integer todayNewMember = defaultZero(reportDao.findMemberCountByDateWithScope(todayString, institutionIds));
        //本周新增会员数
        Integer thisWeekNewMember = defaultZero(reportDao.findMemberCountAfterDateWithScope(thisWeekMondayString, institutionIds));
        //本月新增会员数
        Integer thisMonthNewMember = defaultZero(reportDao.findMemberCountAfterDateWithScope(firstDay4ThisMonthString, institutionIds));

        //今日预约数
        Integer todayOrderNumber = defaultZero(reportDao.findOrderCountByDateWithScope(todayString, institutionIds));
        //本周预约数
        Integer thisWeekOrderNumber = defaultZero(reportDao.findOrderCountAfterDateWithScope(thisWeekMondayString, institutionIds));
        //本月预约数
        Integer thisMonthOrderNumber = defaultZero(reportDao.findOrderCountAfterDateWithScope(firstDay4ThisMonthString, institutionIds));

        //今日到诊数
        Integer todayVisitsNumber = defaultZero(reportDao.findVisitsCountByDateWithScope(todayString, institutionIds));
        //本周到诊数
        Integer thisWeekVisitsNumber = defaultZero(reportDao.findVisitsCountAfterDateWithScope(thisWeekMondayString, institutionIds));
        //本月到诊数
        Integer thisMonthVisitsNumber = defaultZero(reportDao.findVisitsCountAfterDateWithScope(firstDay4ThisMonthString, institutionIds));

        //热门套餐查询(前四条)
        List<Map> hotSetmeal = reportDao.findHotSetmealWithScope(institutionIds);
        if (hotSetmeal == null) {
            hotSetmeal = Collections.emptyList();
        }

        //把数据封装进map集合并返回
        Map<String, Object> result = new HashMap<>();
        result.put("reportDate", todayString);
        result.put("todayNewMember", todayNewMember);
        result.put("totalMember", totalMember);
        result.put("thisWeekNewMember", thisWeekNewMember);
        result.put("thisMonthNewMember", thisMonthNewMember);
        result.put("todayOrderNumber", todayOrderNumber);
        result.put("thisWeekOrderNumber", thisWeekOrderNumber);
        result.put("thisMonthOrderNumber", thisMonthOrderNumber);
        result.put("todayVisitsNumber", todayVisitsNumber);
        result.put("thisWeekVisitsNumber", thisWeekVisitsNumber);
        result.put("thisMonthVisitsNumber", thisMonthVisitsNumber);
        result.put("hotSetmeal", hotSetmeal);
        return result;
    }

    @Override
    public HealthReport generateHealthReport(Map<String, Object> formData) {
        if (formData == null || formData.isEmpty()) {
            throw new IllegalArgumentException("form data is required");
        }
        Integer orderId = toInteger(formData.get("orderId"));
        if (orderId == null) {
            throw new IllegalArgumentException("orderId is required");
        }

        List<Order> orders = orderDao.findByCondition(new Order(orderId));
        if (orders == null || orders.isEmpty()) {
            throw new IllegalArgumentException("order not found");
        }
        Order order = orders.get(0);

        Date now = new Date();
        HealthReport report = new HealthReport();
        report.setOrderId(orderId);
        report.setMemberId(order.getMemberId());
        report.setReportNo(buildReportNo(orderId));
        report.setReportDate(toDate(formData.get("reportDate"), now));
        report.setReportStatus("GENERATED");
        report.setRiskLevel(toText(formData.get("riskLevel"), "中风险"));
        report.setOverallSummary(toText(formData.get("overallSummary"), "本次体检整体情况稳定，建议规律复查"));
        report.setInstitutionName(toText(formData.get("institutionName"), "默认体检中心"));
        report.setPublishedBy(null);
        report.setPublishedTime(null);
        report.setQueryCount(0);
        report.setVersionNo(1);
        report.setCreatedTime(now);
        report.setUpdatedTime(now);

        List<HealthReportItem> items = toReportItems(formData.get("items"), report.getMemberId(), report.getRiskLevel(), orderId, now);
        int indicatorCount = items == null ? 0 : items.size();
        int abnormalCount = 0;
        if (items != null) {
            for (HealthReportItem item : items) {
                if (item != null && item.getIsAbnormal() != null && item.getIsAbnormal() == 1) {
                    abnormalCount++;
                }
            }
        }
        report.setIndicatorCount(indicatorCount);
        report.setAbnormalCount(abnormalCount);

        String keyIndicators = toText(formData.get("keyIndicators"), null);
        if (!StringUtils.hasText(keyIndicators)) {
            report.setKeyIndicators(buildKeyIndicators(items));
        } else {
            report.setKeyIndicators(keyIndicators);
        }

        String abnormalSummary = toText(formData.get("abnormalSummary"), null);
        if (!StringUtils.hasText(abnormalSummary)) {
            report.setAbnormalSummary(buildAbnormalSummary(items));
        } else {
            report.setAbnormalSummary(abnormalSummary);
        }

        reportDao.addHealthReport(report);
        if (items != null) {
            for (HealthReportItem item : items) {
                if (item == null) {
                    continue;
                }
                item.setReportId(report.getId());
                item.setMemberId(report.getMemberId());
                if (item.getCreatedTime() == null) {
                    item.setCreatedTime(now);
                }
                if (item.getIsAbnormal() == null) {
                    item.setIsAbnormal(calcAbnormal(item));
                }
                healthReportItemDao.addHealthReportItem(item);
            }
        }

        String operator = toText(formData.get("operator"), "system");
        addReportVersion(report, "GENERATE", operator, toText(formData.get("changeNote"), "生成初版报告"));
        addAuditRecord(report.getId(), "PENDING", operator, operator, "待审核");
        return report;
    }

    @Override
    public void publishHealthReport(Integer reportId, String operator) {
        updateHealthReportStatus(reportId, "PUBLISHED", operator, "发布报告", true);
        addReportMessage(reportId, "REPORT_PUBLISHED", "体检报告已发布", "您的体检报告已发布，可在报告详情查看。");
        createAutoFollowupTask(reportId);
        addAuditRecord(reportId, "APPROVED", toText(operator, "system"), toText(operator, "system"), "发布=默认审核通过");
    }

    @Override
    public void invalidateHealthReport(Integer reportId, String operator, String reason) {
        String changeNote = StringUtils.hasText(reason) ? reason.trim() : "报告作废";
        updateHealthReportStatus(reportId, "INVALID", operator, changeNote, false);
    }

    @Override
    public void resendHealthReport(Integer reportId, String operator) {
        updateHealthReportStatus(reportId, "RESENT", operator, "报告重发", false);
        addReportMessage(reportId, "REPORT_UPDATED", "体检报告已更新", "您的体检报告已更新，可在报告详情查看。");
    }

    @Override
    public List<HealthReport> findHealthReports(Integer memberId,
                                                String startDate,
                                                String endDate,
                                                String institutionName,
                                                String keyword,
                                                String reportStatus) {
        return reportDao.findHealthReports(memberId, startDate, endDate, institutionName, keyword, reportStatus);
    }

    @Override
    public HealthReport getHealthReportDetail(Integer reportId, Integer memberId, boolean increaseQueryCount) {
        if (reportId == null) {
            throw new IllegalArgumentException("reportId is required");
        }
        HealthReport report = memberId == null
                ? reportDao.findHealthReportById(reportId)
                : reportDao.findHealthReportByIdForMember(reportId, memberId);
        if (report == null) {
            return null;
        }
        if (increaseQueryCount) {
            reportDao.increaseQueryCount(reportId);
            report.setQueryCount(report.getQueryCount() == null ? 1 : report.getQueryCount() + 1);
            if (memberId != null) {
                String operator = "";
                try {
                    Member member = memberDao.findMemberById(memberId);
                    operator = member == null ? "" : toText(member.getPhoneNumber(), "");
                } catch (Exception ignored) {
                }
                logHealthReportAccess(reportId, memberId, operator, "MEMBER", "VIEW_DETAIL", "MOBILE", "");
            }
        }
        return report;
    }

    @Override
    public List<HealthReportVersion> findHealthReportVersions(Integer reportId) {
        if (reportId == null) {
            throw new IllegalArgumentException("reportId is required");
        }
        return reportDao.findHealthReportVersions(reportId);
    }

    @Override
    public Map<String, Object> getHealthReportMetrics(String startDate, String endDate, List<Integer> institutionIds) {
        Integer totalReports = defaultZero(reportDao.countHealthReports(startDate, endDate, institutionIds));
        Integer highRiskReports = defaultZero(reportDao.countHighRiskReports(startDate, endDate, institutionIds));
        Integer abnormalTotal = defaultZero(reportDao.sumAbnormalCount(startDate, endDate, institutionIds));
        Integer indicatorTotal = defaultZero(reportDao.sumIndicatorCount(startDate, endDate, institutionIds));
        Integer totalQueryCount = defaultZero(reportDao.sumQueryCount(startDate, endDate, institutionIds));
        List<Map<String, Object>> statusStats = reportDao.countReportsByStatus(startDate, endDate, institutionIds);

        Map<String, Object> result = new HashMap<>();
        result.put("startDate", startDate);
        result.put("endDate", endDate);
        result.put("reportGenerateCount", totalReports);
        result.put("highRiskCount", highRiskReports);
        result.put("highRiskRate", toRate(highRiskReports, totalReports));
        result.put("abnormalIndicatorCount", abnormalTotal);
        result.put("indicatorCount", indicatorTotal);
        result.put("abnormalRate", toRate(abnormalTotal, indicatorTotal));
        result.put("reportQueryCount", totalQueryCount);
        result.put("avgQueryCount", totalReports == 0 ? "0.00" : String.format(Locale.US, "%.2f", totalQueryCount * 1.0 / totalReports));
        result.put("statusStats", statusStats == null ? Collections.emptyList() : statusStats);
        return result;
    }

    @Override
    public List<HealthReport> findHealthReportsByPatient(Integer memberId,
                                                         String patientIdCard,
                                                         String startDate,
                                                         String endDate,
                                                         String institutionName,
                                                         String keyword,
                                                         String reportStatus) {
        if (memberId == null || !StringUtils.hasText(patientIdCard)) {
            return Collections.emptyList();
        }
        return reportDao.findHealthReportsByPatient(memberId,
                patientIdCard.trim(),
                startDate,
                endDate,
                institutionName,
                keyword,
                reportStatus);
    }

    @Override
    public List<Map<String, Object>> findHealthReportTrend(Integer memberId,
                                                           String patientIdCard,
                                                           String startDate,
                                                           String endDate,
                                                           String institutionName) {
        if (memberId == null) {
            return Collections.emptyList();
        }
        String idCard = StringUtils.hasText(patientIdCard) ? patientIdCard.trim() : null;
        return reportDao.findHealthReportTrend(memberId, idCard, startDate, endDate, institutionName);
    }

    @Override
    public List<HealthReportItem> findHealthReportItems(Integer reportId, Integer memberId) {
        if (reportId == null) {
            throw new IllegalArgumentException("reportId is required");
        }
        if (memberId != null) {
            HealthReport report = reportDao.findHealthReportByIdForMember(reportId, memberId);
            if (report == null) {
                return Collections.emptyList();
            }
        }
        List<HealthReportItem> items = healthReportItemDao.findByReportId(reportId);
        return items == null ? Collections.emptyList() : items;
    }

    @Override
    public List<Map<String, Object>> findHealthReportIndicatorOptions(Integer memberId,
                                                                      String patientIdCard,
                                                                      String startDate,
                                                                      String endDate,
                                                                      String institutionName) {
        if (memberId == null) {
            return Collections.emptyList();
        }
        String idCard = StringUtils.hasText(patientIdCard) ? patientIdCard.trim() : null;
        List<Map<String, Object>> data = healthReportItemDao.findIndicatorOptions(memberId, idCard, startDate, endDate, institutionName);
        return data == null ? Collections.emptyList() : data;
    }

    @Override
    public List<Map<String, Object>> findHealthReportIndicatorTrend(Integer memberId,
                                                                    String patientIdCard,
                                                                    String indicatorCode,
                                                                    String startDate,
                                                                    String endDate,
                                                                    String institutionName) {
        if (memberId == null) {
            return Collections.emptyList();
        }
        String idCard = StringUtils.hasText(patientIdCard) ? patientIdCard.trim() : null;
        String code = StringUtils.hasText(indicatorCode) ? indicatorCode.trim() : null;
        List<Map<String, Object>> data = healthReportItemDao.findIndicatorTrend(memberId, idCard, code, startDate, endDate, institutionName);
        return data == null ? Collections.emptyList() : data;
    }

    @Override
    public List<Map<String, Object>> listHealthReportsForAudit(String auditStatus,
                                                               String reportStatus,
                                                               String startDate,
                                                               String endDate,
                                                               String keyword,
                                                               List<Integer> institutionIds) {
        if (healthReportAuditDao == null) {
            return Collections.emptyList();
        }
        List<Map<String, Object>> data = healthReportAuditDao.listReportsForAudit(
                StringUtils.hasText(auditStatus) ? auditStatus.trim() : null,
                StringUtils.hasText(reportStatus) ? reportStatus.trim() : null,
                StringUtils.hasText(startDate) ? startDate.trim() : null,
                StringUtils.hasText(endDate) ? endDate.trim() : null,
                StringUtils.hasText(keyword) ? keyword.trim() : null,
                institutionIds);
        return data == null ? Collections.emptyList() : data;
    }

    @Override
    public Map<String, Object> getLatestHealthReportAudit(Integer reportId) {
        if (reportId == null || healthReportAuditDao == null) {
            return Collections.emptyMap();
        }
        Map<String, Object> data = healthReportAuditDao.findLatestByReportId(reportId);
        return data == null ? Collections.emptyMap() : data;
    }

    @Override
    public void approveHealthReportAudit(Integer reportId, String auditor, String signature, String remark, List<Integer> institutionIds) {
        if (reportId == null) {
            throw new IllegalArgumentException("reportId is required");
        }
        assertReportAccessible(reportId, institutionIds);
        String op = toText(auditor, "system");
        updateHealthReportStatus(reportId, "PUBLISHED", op, StringUtils.hasText(remark) ? remark.trim() : "审核通过", true);
        addReportMessage(reportId, "REPORT_PUBLISHED", "体检报告已发布", "您的体检报告已发布，可在报告详情查看。");
        createAutoFollowupTask(reportId);
        addAuditRecord(reportId, "APPROVED", op, toText(signature, op), toText(remark, "审核通过"));
        logHealthReportAccess(reportId, null, op, "MANAGER", "AUDIT_APPROVE", "BACKEND", "");
    }

    @Override
    public void rejectHealthReportAudit(Integer reportId, String auditor, String remark, List<Integer> institutionIds) {
        if (reportId == null) {
            throw new IllegalArgumentException("reportId is required");
        }
        assertReportAccessible(reportId, institutionIds);
        String op = toText(auditor, "system");
        addAuditRecord(reportId, "REJECTED", op, op, toText(remark, "审核驳回"));
        logHealthReportAccess(reportId, null, op, "MANAGER", "AUDIT_REJECT", "BACKEND", "");
    }

    @Override
    public void logHealthReportAccess(Integer reportId,
                                      Integer memberId,
                                      String operator,
                                      String role,
                                      String action,
                                      String channel,
                                      String remark) {
        if (reportId == null || healthReportAccessLogDao == null) {
            return;
        }
        try {
            HealthReportAccessLog log = new HealthReportAccessLog();
            log.setReportId(reportId);
            log.setMemberId(memberId);
            log.setOperator(toText(operator, ""));
            log.setRole(toText(role, ""));
            log.setAction(toText(action, "VIEW_DETAIL"));
            log.setChannel(toText(channel, ""));
            log.setRemark(toText(remark, ""));
            log.setCreatedTime(new Date());
            healthReportAccessLogDao.addLog(log);
        } catch (Exception ignored) {
        }
    }

    @Override
    public List<Map<String, Object>> listHealthReportAccessLogs(Integer reportId, String action) {
        if (reportId == null || healthReportAccessLogDao == null) {
            return Collections.emptyList();
        }
        List<Map<String, Object>> data = healthReportAccessLogDao.listByReportId(reportId, StringUtils.hasText(action) ? action.trim() : null);
        return data == null ? Collections.emptyList() : data;
    }

    @Override
    public List<Map<String, Object>> getHealthManagerWorkload(String startDate, String endDate, List<Integer> institutionIds) {
        List<Map<String, Object>> data = reportDao.getHealthManagerWorkload(startDate, endDate, institutionIds);
        return data == null ? Collections.emptyList() : data;
    }

    private void assertReportAccessible(Integer reportId, List<Integer> institutionIds) {
        if (institutionIds == null) {
            return;
        }
        if (institutionIds.isEmpty()) {
            throw new IllegalArgumentException("无权限访问该机构数据");
        }
        HealthReport report = reportDao.findHealthReportById(reportId);
        if (report == null) {
            throw new IllegalArgumentException("report not found");
        }
        Integer orderId = report.getOrderId();
        if (orderId == null) {
            throw new IllegalArgumentException("report order not found");
        }
        List<Order> orders = orderDao.findByCondition(new Order(orderId));
        if (orders == null || orders.isEmpty()) {
            throw new IllegalArgumentException("order not found");
        }
        Integer institutionId = orders.get(0) == null ? null : orders.get(0).getAddress_id();
        if (institutionId == null || !institutionIds.contains(institutionId)) {
            throw new IllegalArgumentException("无权限访问该机构数据");
        }
    }

    private void updateHealthReportStatus(Integer reportId, String status, String operator, String changeNote, boolean setPublishInfo) {
        if (reportId == null) {
            throw new IllegalArgumentException("reportId is required");
        }
        HealthReport report = reportDao.findHealthReportById(reportId);
        if (report == null) {
            throw new IllegalArgumentException("report not found");
        }

        Date now = new Date();
        report.setReportStatus(status);
        report.setUpdatedTime(now);
        if (setPublishInfo) {
            report.setPublishedTime(now);
            report.setPublishedBy(toText(operator, "system"));
        }
        Integer versionNo = report.getVersionNo() == null ? 1 : report.getVersionNo() + 1;
        report.setVersionNo(versionNo);
        reportDao.updateHealthReport(report);

        addReportVersion(report, status, toText(operator, "system"), changeNote);
    }

    private void addReportVersion(HealthReport report, String operationType, String operator, String changeNote) {
        Integer maxVersionNo = reportDao.findMaxReportVersionNo(report.getId());
        HealthReportVersion version = new HealthReportVersion();
        version.setReportId(report.getId());
        version.setVersionNo(maxVersionNo == null ? 1 : maxVersionNo + 1);
        version.setReportStatus(report.getReportStatus());
        version.setRiskLevel(report.getRiskLevel());
        version.setAbnormalCount(report.getAbnormalCount());
        version.setIndicatorCount(report.getIndicatorCount());
        version.setOverallSummary(report.getOverallSummary());
        version.setAbnormalSummary(report.getAbnormalSummary());
        version.setOperationType(operationType);
        version.setOperationBy(operator);
        version.setChangeNote(changeNote);
        version.setCreatedTime(new Date());
        reportDao.addHealthReportVersion(version);
    }

    private void addReportMessage(Integer reportId, String templateCode, String title, String content) {
        if (reportId == null || memberMessageDao == null) {
            return;
        }
        try {
            HealthReport report = reportDao.findHealthReportById(reportId);
            if (report == null || report.getMemberId() == null) {
                return;
            }

            String reportNo = report.getReportNo() == null ? String.valueOf(reportId) : report.getReportNo();
            Map<String, Object> vars = new HashMap<>();
            vars.put("reportNo", reportNo);
            vars.put("reportDate", report.getReportDate() == null ? "-" : DateUtils.parseDate2String(report.getReportDate()));

            if (notificationSender != null) {
                notificationSender.sendInAppTemplate(report.getMemberId(),
                        templateCode,
                        vars,
                        "REPORT",
                        title == null ? "报告提醒" : title,
                        content == null ? "报告已更新" : content,
                        "REPORT_DETAIL",
                        reportId,
                        null);
                trySendReportEmailAsync(report.getMemberId(),
                        templateCode,
                        vars,
                        "体检预约与报告管理系统-报告提醒",
                        (content == null ? "您的体检报告已更新，可在报告详情查看。" : content));
                return;
            }

            MemberMessage message = new MemberMessage();
            message.setMemberId(report.getMemberId());
            message.setCategory("REPORT");
            message.setTitle(title == null ? "报告提醒" : title);
            message.setContent(content == null ? "报告已更新" : content);
            message.setLinkType("REPORT_DETAIL");
            message.setLinkId(reportId);
            message.setIsRead(0);
            memberMessageDao.insert(message);
        } catch (Exception ignored) {
        }
    }

    private void trySendReportEmailAsync(Integer memberId,
                                        String templateCode,
                                        Map<String, Object> vars,
                                        String defaultTitle,
                                        String defaultContent) {
        if (notificationSender == null || memberId == null || memberDao == null) {
            return;
        }
        String email = "";
        try {
            Member m = memberDao.findMemberById(memberId);
            email = m == null || m.getEmail() == null ? "" : m.getEmail().trim();
        } catch (Exception ignored) {
        }
        if (email.isEmpty()) {
            return;
        }
        notificationSender.sendEmailTemplate(email, memberId, templateCode, vars, defaultTitle, defaultContent);
    }

    private void addAuditRecord(Integer reportId, String auditStatus, String auditor, String signature, String remark) {
        if (reportId == null || healthReportAuditDao == null) {
            return;
        }
        try {
            HealthReportAudit audit = new HealthReportAudit();
            audit.setReportId(reportId);
            audit.setAuditStatus(toText(auditStatus, "PENDING"));
            audit.setAuditor(toText(auditor, "system"));
            audit.setSignature(toText(signature, ""));
            audit.setRemark(toText(remark, ""));
            audit.setAuditTime(new Date());
            healthReportAuditDao.addAudit(audit);
        } catch (Exception ignored) {
        }
    }

    private void createAutoFollowupTask(Integer reportId) {
        if (reportId == null || followupTaskDao == null) {
            return;
        }
        try {
            HealthReport report = reportDao.findHealthReportById(reportId);
            if (report == null || report.getMemberId() == null) {
                return;
            }

            String riskLevel = report.getRiskLevel() == null ? "" : report.getRiskLevel();
            if (!shouldCreateFollowupByRisk(riskLevel)) {
                return;
            }

            Member member = memberDao.findMemberById(report.getMemberId());
            String managerName = (member != null && StringUtils.hasText(member.getHealthmanager()))
                    ? member.getHealthmanager().trim()
                    : "管理员";

            int existed = followupTaskDao.countByReportAndManager(reportId, managerName);
            if (existed > 0) {
                return;
            }

            Date now = new Date();
            FollowupTask task = new FollowupTask();
            task.setMemberId(report.getMemberId());
            task.setReportId(reportId);
            task.setManagerName(managerName);
            task.setRiskLevel(riskLevel);
            task.setStatus("PENDING");
            task.setGoal(buildFollowupGoal(riskLevel));
            task.setCreatedTime(now);
            task.setUpdatedTime(now);
            task.setDueDate(calcFollowupDueDate(now, riskLevel));
            task.setDoneNote("");
            followupTaskDao.addTask(task);

            if (memberMessageDao != null) {
                MemberMessage message = new MemberMessage();
                message.setMemberId(report.getMemberId());
                message.setCategory("SYSTEM");
                message.setTitle("随访提醒");
                message.setContent("健康管理师将对您的报告进行随访，请在咨询中心与管理师保持沟通。");
                message.setLinkType("CONSULT_CENTER");
                message.setLinkId(null);
                message.setIsRead(0);
                memberMessageDao.insert(message);
            }
        } catch (Exception ignored) {
        }
    }

    private boolean shouldCreateFollowupByRisk(String riskLevel) {
        if (!StringUtils.hasText(riskLevel)) {
            return false;
        }
        String r = riskLevel.trim();
        return r.contains("高") || r.contains("中") || "HIGH".equalsIgnoreCase(r) || "HIGH_RISK".equalsIgnoreCase(r) || "MEDIUM".equalsIgnoreCase(r);
    }

    private String buildFollowupGoal(String riskLevel) {
        String r = riskLevel == null ? "" : riskLevel.trim();
        if (r.contains("高") || "HIGH".equalsIgnoreCase(r) || "HIGH_RISK".equalsIgnoreCase(r)) {
            return "高风险随访：确认异常指标原因，督促干预执行，并安排复查/就医建议";
        }
        if (r.contains("中") || "MEDIUM".equalsIgnoreCase(r)) {
            return "中风险随访：复核异常指标，提醒生活方式干预与复查计划";
        }
        return "随访：健康建议回访与复查提醒";
    }

    private Date calcFollowupDueDate(Date now, String riskLevel) {
        Calendar c = Calendar.getInstance();
        c.setTime(now == null ? new Date() : now);
        String r = riskLevel == null ? "" : riskLevel.trim();
        int days = 14;
        if (r.contains("高") || "HIGH".equalsIgnoreCase(r) || "HIGH_RISK".equalsIgnoreCase(r)) {
            days = 3;
        } else if (r.contains("中") || "MEDIUM".equalsIgnoreCase(r)) {
            days = 7;
        }
        c.add(Calendar.DAY_OF_MONTH, days);
        return c.getTime();
    }

    private String buildReportNo(Integer orderId) {
        String stamp = new java.text.SimpleDateFormat("yyyyMMddHHmmss").format(new Date());
        return "RPT" + stamp + String.format("%04d", orderId);
    }

    private Integer toInteger(Object value) {
        if (value == null) {
            return null;
        }
        return Integer.valueOf(String.valueOf(value));
    }

    private Integer toIntegerDefault(Object value, Integer defaultValue) {
        Integer parsed = toInteger(value);
        return parsed == null ? defaultValue : parsed;
    }

    private String toText(Object value, String defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        String text = String.valueOf(value).trim();
        return text.isEmpty() ? defaultValue : text;
    }

    private Date toDate(Object value, Date defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        String text = String.valueOf(value).trim();
        if (text.isEmpty()) {
            return defaultValue;
        }
        try {
            return DateUtils.parseString2Date(text, "yyyy-MM-dd");
        } catch (Exception e) {
            return defaultValue;
        }
    }

    private List<HealthReportItem> toReportItems(Object itemsObj,
                                                 Integer memberId,
                                                 String riskLevel,
                                                 Integer orderId,
                                                 Date now) {
        List<HealthReportItem> items = new ArrayList<>();
        if (itemsObj instanceof List) {
            for (Object o : (List) itemsObj) {
                if (!(o instanceof Map)) {
                    continue;
                }
                Map m = (Map) o;
                HealthReportItem item = new HealthReportItem();
                item.setMemberId(memberId);
                item.setIndicatorCode(toText(m.get("indicatorCode"), null));
                item.setIndicatorName(toText(m.get("indicatorName"), null));
                item.setUnit(toText(m.get("unit"), null));
                item.setValueNum(toDouble(m.get("valueNum")));
                if (item.getValueNum() == null) {
                    item.setValueNum(toDouble(m.get("value")));
                }
                item.setValueText(toText(m.get("valueText"), null));
                item.setRefMin(toDouble(m.get("refMin")));
                item.setRefMax(toDouble(m.get("refMax")));
                item.setIsAbnormal(toInteger(m.get("isAbnormal")));
                item.setCreatedTime(now);
                if (item.getIsAbnormal() == null) {
                    item.setIsAbnormal(calcAbnormal(item));
                }
                if (StringUtils.hasText(item.getIndicatorCode()) || StringUtils.hasText(item.getIndicatorName())) {
                    items.add(item);
                }
            }
        }
        if (!items.isEmpty()) {
            return items;
        }
        return buildDefaultIndicatorItems(memberId, orderId, riskLevel, now);
    }

    private List<HealthReportItem> buildDefaultIndicatorItems(Integer memberId, Integer orderId, String riskLevel, Date now) {
        List<IndicatorDef> defs = Arrays.asList(
                new IndicatorDef("BP_SYS", "血压(收缩压)", 90d, 140d, "mmHg"),
                new IndicatorDef("BP_DIA", "血压(舒张压)", 60d, 90d, "mmHg"),
                new IndicatorDef("GLU", "空腹血糖", 3.9d, 6.1d, "mmol/L"),
                new IndicatorDef("TC", "总胆固醇", 3.1d, 5.2d, "mmol/L"),
                new IndicatorDef("BMI", "BMI", 18.5d, 24.0d, "")
        );

        long seed = (orderId == null ? 0 : orderId) * 131L + (memberId == null ? 0 : memberId);
        Random r = new Random(seed);
        double abnormalProb = 0.08;
        if (riskLevel != null && riskLevel.contains("高")) {
            abnormalProb = 0.55;
        } else if (riskLevel != null && riskLevel.contains("中")) {
            abnormalProb = 0.28;
        }

        List<HealthReportItem> items = new ArrayList<>();
        for (IndicatorDef def : defs) {
            double refMin = def.refMin;
            double refMax = def.refMax;
            double range = Math.max(0.01, refMax - refMin);

            boolean abnormal = r.nextDouble() < abnormalProb;
            double value;
            if (abnormal) {
                boolean high = r.nextBoolean();
                value = high
                        ? refMax + (0.10 + r.nextDouble() * 0.35) * range
                        : refMin - (0.10 + r.nextDouble() * 0.20) * range;
            } else {
                value = refMin + r.nextDouble() * range;
            }
            value = Math.round(value * 100.0) / 100.0;

            HealthReportItem item = new HealthReportItem();
            item.setMemberId(memberId);
            item.setIndicatorCode(def.code);
            item.setIndicatorName(def.name);
            item.setValueNum(value);
            item.setUnit(def.unit);
            item.setRefMin(refMin);
            item.setRefMax(refMax);
            item.setIsAbnormal(calcAbnormal(item));
            item.setCreatedTime(now);
            items.add(item);
        }
        return items;
    }

    private String buildKeyIndicators(List<HealthReportItem> items) {
        if (items == null || items.isEmpty()) {
            return "血压、血糖、血脂";
        }
        StringBuilder sb = new StringBuilder();
        int max = Math.min(3, items.size());
        for (int i = 0; i < max; i++) {
            HealthReportItem item = items.get(i);
            if (item == null || !StringUtils.hasText(item.getIndicatorName())) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append("、");
            }
            sb.append(item.getIndicatorName());
        }
        return sb.length() == 0 ? "血压、血糖、血脂" : sb.toString();
    }

    private String buildAbnormalSummary(List<HealthReportItem> items) {
        if (items == null || items.isEmpty()) {
            return "未见明显异常";
        }
        StringBuilder sb = new StringBuilder();
        for (HealthReportItem item : items) {
            if (item == null || item.getIsAbnormal() == null || item.getIsAbnormal() != 1) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append("；");
            }
            sb.append(item.getIndicatorName() == null ? "指标" : item.getIndicatorName()).append("异常");
        }
        return sb.length() == 0 ? "未见明显异常" : sb.toString();
    }

    private Integer calcAbnormal(HealthReportItem item) {
        if (item == null) {
            return 0;
        }
        Double v = item.getValueNum();
        Double min = item.getRefMin();
        Double max = item.getRefMax();
        if (v == null || min == null || max == null) {
            return 0;
        }
        return (v < min || v > max) ? 1 : 0;
    }

    private Double toDouble(Object o) {
        if (o == null) {
            return null;
        }
        if (o instanceof Number) {
            return ((Number) o).doubleValue();
        }
        try {
            String s = String.valueOf(o).trim();
            if (s.isEmpty()) {
                return null;
            }
            return Double.parseDouble(s);
        } catch (Exception e) {
            return null;
        }
    }

    private static class IndicatorDef {
        private final String code;
        private final String name;
        private final Double refMin;
        private final Double refMax;
        private final String unit;

        private IndicatorDef(String code, String name, Double refMin, Double refMax, String unit) {
            this.code = code;
            this.name = name;
            this.refMin = refMin;
            this.refMax = refMax;
            this.unit = unit;
        }
    }

    private Integer defaultZero(Integer value) {
        return value == null ? 0 : value;
    }

    private String toRate(Integer numerator, Integer denominator) {
        if (denominator == null || denominator == 0) {
            return "0.00%";
        }
        double ratio = (numerator == null ? 0 : numerator) * 100.0 / denominator;
        return String.format(Locale.US, "%.2f%%", ratio);
    }
}





