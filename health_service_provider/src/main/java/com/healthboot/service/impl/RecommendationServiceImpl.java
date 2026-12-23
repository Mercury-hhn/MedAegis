package com.healthboot.service.impl;

import com.healthboot.dao.MemberDao;
import com.healthboot.dao.OrderDao;
import com.healthboot.dao.ReportDao;
import com.healthboot.dao.SetmealDao;
import com.healthboot.dto.RecommendationPlan;
import com.healthboot.pojo.HealthReport;
import com.healthboot.pojo.Member;
import com.healthboot.pojo.Order;
import com.healthboot.pojo.Setmeal;
import com.healthboot.service.RecommendationService;
import org.apache.dubbo.config.annotation.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class RecommendationServiceImpl implements RecommendationService {

    @Autowired
    private MemberDao memberDao;

    @Autowired
    private OrderDao orderDao;

    @Autowired
    private ReportDao reportDao;

    @Autowired
    private SetmealDao setmealDao;

    @Override
    public RecommendationPlan generatePlan(Integer memberId) {
        if (memberId == null || memberId <= 0) {
            throw new IllegalArgumentException("会员ID不能为空");
        }
        Member member = memberDao.findMemberById(memberId);
        if (member == null) {
            throw new IllegalArgumentException("会员不存在");
        }

        List<Order> orders = safeOrders(orderDao.findByMemberIdWithCondition(memberId));
        List<HealthReport> reports = safeReports(reportDao.findHealthReports(memberId, null, null, null, null, null));
        List<Setmeal> setmeals = safeSetmeals(setmealDao.findAll());

        RecommendationPlan plan = new RecommendationPlan();
        plan.setMemberId(memberId);
        plan.setSuggestedPackages(buildSuggestedPackages(member, orders, reports, setmeals));
        plan.setDietAdvice(buildDietAdvice(member, reports));
        plan.setSportAdvice(buildSportAdvice(member, reports));
        plan.setFollowUpSchedule(buildFollowUpSchedule(member, orders, reports));
        return plan;
    }

    private List<String> buildSuggestedPackages(Member member,
                                                List<Order> orders,
                                                List<HealthReport> reports,
                                                List<Setmeal> setmeals) {
        LinkedHashSet<String> result = new LinkedHashSet<String>();

        for (Order order : orders) {
            if (order == null || order.getSetmealId() == null) {
                continue;
            }
            List<String> names = setmealDao.findSetmealNameById(order.getSetmealId());
            if (names == null) {
                continue;
            }
            for (String name : names) {
                if (StringUtils.hasText(name)) {
                    result.add(name.trim());
                }
            }
            if (result.size() >= 2) {
                break;
            }
        }

        if (result.size() < 3) {
            List<Setmeal> ranked = new ArrayList<Setmeal>(setmeals);
            Collections.sort(ranked, new Comparator<Setmeal>() {
                @Override
                public int compare(Setmeal left, Setmeal right) {
                    return Integer.compare(scoreSetmeal(right, member, reports), scoreSetmeal(left, member, reports));
                }
            });
            for (Setmeal setmeal : ranked) {
                if (setmeal == null || !StringUtils.hasText(setmeal.getName())) {
                    continue;
                }
                result.add(setmeal.getName().trim());
                if (result.size() >= 3) {
                    break;
                }
            }
        }

        if (result.isEmpty()) {
            result.add("基础体检套餐");
            result.add("年度健康复查套餐");
        }
        return new ArrayList<String>(result);
    }

    private int scoreSetmeal(Setmeal setmeal, Member member, List<HealthReport> reports) {
        int score = 0;
        if (setmeal == null) {
            return score;
        }
        String sex = normalize(member == null ? null : member.getSex());
        String setmealSex = normalize(setmeal.getSex());
        if (!StringUtils.hasText(setmealSex) || "0".equals(setmealSex) || "不限".equals(setmealSex)) {
            score += 2;
        } else if (("男".equals(sex) && ("1".equals(setmealSex) || "男".equals(setmealSex)))
                || ("女".equals(sex) && ("2".equals(setmealSex) || "女".equals(setmealSex)))) {
            score += 4;
        }

        Integer age = resolveAge(member);
        if (age != null && age > 0 && StringUtils.hasText(setmeal.getAge())) {
            String ageText = setmeal.getAge().replace("岁", "").trim();
            if (ageText.matches("\\d+[-~]\\d+")) {
                String[] parts = ageText.split("[-~]");
                int start = Integer.parseInt(parts[0]);
                int end = Integer.parseInt(parts[1]);
                if (age >= start && age <= end) {
                    score += 3;
                }
            } else if (ageText.contains("+") || ageText.contains("以上")) {
                String digits = ageText.replaceAll("[^0-9]", "");
                if (digits.matches("\\d+")) {
                    int start = Integer.parseInt(digits);
                    if (age >= start) {
                        score += 3;
                    }
                }
            }
        } else {
            score += 1;
        }

        HealthReport latest = latestReport(reports);
        if (latest != null) {
            String riskLevel = normalize(latest.getRiskLevel());
            if (riskLevel.contains("高")) {
                score += containsKeyword(setmeal, "心血管", "血脂", "肝", "糖") ? 4 : 1;
            } else if (riskLevel.contains("中")) {
                score += containsKeyword(setmeal, "复查", "专项", "筛查") ? 3 : 1;
            } else {
                score += containsKeyword(setmeal, "基础", "常规", "年度") ? 3 : 1;
            }
        }
        return score;
    }

    private boolean containsKeyword(Setmeal setmeal, String... keywords) {
        String text = normalize(setmeal.getName()) + " " + normalize(setmeal.getRemark()) + " " + normalize(setmeal.getAttention());
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private String buildDietAdvice(Member member, List<HealthReport> reports) {
        Integer age = resolveAge(member);
        HealthReport latest = latestReport(reports);
        if (latest != null && latest.getAbnormalCount() != null && latest.getAbnormalCount() > 3) {
            return "近期存在多项异常指标，建议先执行清淡饮食，控制油盐糖摄入，每周记录体重和血压，并按报告建议优先复查。";
        }
        if (latest != null && normalize(latest.getRiskLevel()).contains("高")) {
            return "当前报告风险等级偏高，建议三餐规律、少油少盐，避免高糖饮料和夜宵，至少连续4周保持饮食记录。";
        }
        if (age != null && age >= 45) {
            return "建议保持高纤维、优质蛋白和低脂饮食结构，减少精制糖和高胆固醇食物摄入，按季度做一次饮食复盘。";
        }
        return "建议保持规律三餐和足量饮水，优先选择蔬果、全谷物和优质蛋白，减少高油高糖零食摄入。";
    }

    private String buildSportAdvice(Member member, List<HealthReport> reports) {
        Integer age = resolveAge(member);
        HealthReport latest = latestReport(reports);
        if (latest != null && normalize(latest.getRiskLevel()).contains("高")) {
            return "建议先从低强度运动开始，如快走、拉伸或骑行，每周5次、每次30分钟，运动前后关注心率和不适反应。";
        }
        if (age != null && age >= 50) {
            return "建议采用快走、游泳、椭圆机等中低冲击运动，每周累计150分钟，并配合2次轻力量训练。";
        }
        return "建议每周保持3到5次有氧运动，并结合核心力量或拉伸训练，逐步形成固定运动节奏。";
    }

    private String buildFollowUpSchedule(Member member, List<Order> orders, List<HealthReport> reports) {
        HealthReport latest = latestReport(reports);
        if (latest != null) {
            String riskLevel = normalize(latest.getRiskLevel());
            if (riskLevel.contains("高")) {
                return "建议2周内完成首次随访，1个月内安排复查，之后按月跟踪直到指标稳定。";
            }
            if (riskLevel.contains("中")) {
                return "建议1个月内完成随访沟通，3个月内安排复查或专项筛查。";
            }
            String reportDate = formatDate(latest.getReportDate());
            return StringUtils.hasText(reportDate)
                    ? "最近一次报告日期为" + reportDate + "，建议6个月内复评一次，持续关注生活方式执行情况。"
                    : "建议6个月内安排一次复评，并保持年度体检节奏。";
        }

        if (!orders.isEmpty()) {
            Order latestOrder = orders.get(0);
            String orderDate = latestOrder.getOrderDate() == null ? "近期" : formatDate(latestOrder.getOrderDate());
            return orderDate + "已有预约记录，建议体检完成后7天内查看报告，必要时预约健康管理师解读。";
        }
        return "当前暂无预约和报告记录，建议先完成基础体检建档，再按年度进行常规复查。";
    }

    private HealthReport latestReport(List<HealthReport> reports) {
        HealthReport latest = null;
        for (HealthReport report : reports) {
            if (report == null) {
                continue;
            }
            if (latest == null) {
                latest = report;
                continue;
            }
            Date currentDate = report.getReportDate() == null ? report.getCreatedTime() : report.getReportDate();
            Date latestDate = latest.getReportDate() == null ? latest.getCreatedTime() : latest.getReportDate();
            if (currentDate != null && (latestDate == null || currentDate.after(latestDate))) {
                latest = report;
            }
        }
        return latest;
    }

    private Integer resolveAge(Member member) {
        if (member == null) {
            return null;
        }
        if (member.getAge() != null && member.getAge() > 0) {
            return member.getAge();
        }
        if (member.getBirthday() == null) {
            return null;
        }
        Calendar birthday = Calendar.getInstance();
        birthday.setTime(member.getBirthday());
        Calendar today = Calendar.getInstance();
        int age = today.get(Calendar.YEAR) - birthday.get(Calendar.YEAR);
        if (today.get(Calendar.DAY_OF_YEAR) < birthday.get(Calendar.DAY_OF_YEAR)) {
            age--;
        }
        return age < 0 ? null : age;
    }

    private List<Order> safeOrders(List<Order> orders) {
        if (orders == null) {
            return Collections.emptyList();
        }
        return orders;
    }

    private List<HealthReport> safeReports(List<HealthReport> reports) {
        if (reports == null) {
            return Collections.emptyList();
        }
        return reports;
    }

    private List<Setmeal> safeSetmeals(List<Setmeal> setmeals) {
        if (setmeals == null) {
            return Collections.emptyList();
        }
        return setmeals;
    }

    private String normalize(String text) {
        return text == null ? "" : text.trim();
    }

    private String formatDate(Date date) {
        if (date == null) {
            return "";
        }
        return new SimpleDateFormat("yyyy-MM-dd").format(date);
    }
}
