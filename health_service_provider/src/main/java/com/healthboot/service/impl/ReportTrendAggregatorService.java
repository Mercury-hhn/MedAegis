package com.healthboot.service.impl;

import com.healthboot.ai.DeterministicTrendCalculator;
import com.healthboot.dao.HealthReportItemDao;
import com.healthboot.dao.ReportDao;
import com.healthboot.dto.IndicatorTrendItemDto;
import com.healthboot.pojo.HealthReport;
import com.healthboot.pojo.HealthReportItem;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 多期报告趋势聚合服务（ReportTrendAggregatorService）：
 * 拉取会员最近 2–3 次体检报告及检验指标项，在 Java 后端通过确定性代码计算差值与变化方向，
 * 严禁让 LLM 自行做数值加减。
 */
@Service
public class ReportTrendAggregatorService {

    private static final int DEFAULT_RECENT_LIMIT = 3;

    private final DeterministicTrendCalculator calculator = new DeterministicTrendCalculator();

    @Autowired(required = false)
    private ReportDao reportDao;

    @Autowired(required = false)
    private HealthReportItemDao healthReportItemDao;

    public ReportTrendAggregatorService() {
    }

    public ReportTrendAggregatorService(ReportDao reportDao, HealthReportItemDao healthReportItemDao) {
        this.reportDao = reportDao;
        this.healthReportItemDao = healthReportItemDao;
    }

    public TrendBundle aggregateRecentTrends(Integer memberId, Integer focusReportId, int limitReports) {
        if (memberId == null || reportDao == null || healthReportItemDao == null) {
            return TrendBundle.empty();
        }
        int limit = limitReports <= 0 ? DEFAULT_RECENT_LIMIT : Math.min(limitReports, 5);
        List<HealthReport> allReports;
        try {
            allReports = reportDao.findHealthReports(memberId, null, null, null, null, null);
        } catch (Exception ignored) {
            return TrendBundle.empty();
        }
        if (allReports == null || allReports.isEmpty()) {
            return TrendBundle.empty();
        }

        // 按报告日期降序取最近 limit 期（如果指定 focusReportId 且不在前 limit 中则强制纳入）
        List<HealthReport> sortedDesc = new ArrayList<>(allReports);
        Collections.sort(sortedDesc, new Comparator<HealthReport>() {
            @Override
            public int compare(HealthReport a, HealthReport b) {
                long ta = a.getReportDate() == null ? 0L : a.getReportDate().getTime();
                long tb = b.getReportDate() == null ? 0L : b.getReportDate().getTime();
                int cmp = Long.compare(tb, ta);
                if (cmp != 0) {
                    return cmp;
                }
                int ia = a.getId() == null ? 0 : a.getId();
                int ib = b.getId() == null ? 0 : b.getId();
                return Integer.compare(ib, ia);
            }
        });

        List<HealthReport> selected = new ArrayList<>();
        HealthReport focusReport = null;
        for (HealthReport r : sortedDesc) {
            if (r == null) {
                continue;
            }
            if (focusReportId != null && focusReportId.equals(r.getId())) {
                focusReport = r;
            }
            if (selected.size() < limit) {
                selected.add(r);
            }
        }
        if (focusReport != null && !selected.contains(focusReport)) {
            if (selected.size() >= limit && !selected.isEmpty()) {
                selected.set(selected.size() - 1, focusReport);
            } else {
                selected.add(focusReport);
            }
        }
        if (focusReport == null && !selected.isEmpty()) {
            focusReport = selected.get(0);
        }

        Map<Integer, List<HealthReportItem>> itemsByReport = new HashMap<>();
        for (HealthReport report : selected) {
            if (report.getId() == null) {
                continue;
            }
            try {
                List<HealthReportItem> items = healthReportItemDao.findByReportId(report.getId());
                if (items != null && !items.isEmpty()) {
                    itemsByReport.put(report.getId(), items);
                }
            } catch (Exception ignored) {
            }
        }

        List<IndicatorTrendItemDto> trends = calculator.computeTrends(selected, itemsByReport);
        String promptSummary = calculator.formatPromptContext(trends);
        String latestRisk = focusReport == null ? null : focusReport.getRiskLevel();
        String latestSummary = focusReport == null ? "" : buildFocusReportSummary(focusReport);

        return new TrendBundle(trends, promptSummary, latestRisk, latestSummary, selected.size());
    }

    public TrendBundle aggregateRecentTrends(Integer memberId, Integer focusReportId) {
        return aggregateRecentTrends(memberId, focusReportId, DEFAULT_RECENT_LIMIT);
    }

    private String buildFocusReportSummary(HealthReport report) {
        StringBuilder sb = new StringBuilder();
        if (report.getRiskLevel() != null) {
            sb.append("风险等级：").append(report.getRiskLevel()).append("；");
        }
        if (report.getAbnormalCount() != null) {
            sb.append("异常指标数：").append(report.getAbnormalCount())
                    .append("/").append(report.getIndicatorCount() == null ? "-" : report.getIndicatorCount()).append("；");
        }
        if (report.getKeyIndicators() != null && !report.getKeyIndicators().trim().isEmpty()) {
            sb.append("关键指标：").append(report.getKeyIndicators().trim()).append("；");
        }
        if (report.getOverallSummary() != null && !report.getOverallSummary().trim().isEmpty()) {
            sb.append("总评：").append(report.getOverallSummary().trim());
        }
        return sb.toString();
    }

    public static class TrendBundle {
        private final List<IndicatorTrendItemDto> trends;
        private final String promptContext;
        private final String latestRiskLevel;
        private final String latestReportSummary;
        private final int reportCount;

        public TrendBundle(List<IndicatorTrendItemDto> trends,
                           String promptContext,
                           String latestRiskLevel,
                           String latestReportSummary,
                           int reportCount) {
            this.trends = trends == null ? Collections.<IndicatorTrendItemDto>emptyList() : trends;
            this.promptContext = promptContext == null ? "" : promptContext;
            this.latestRiskLevel = latestRiskLevel;
            this.latestReportSummary = latestReportSummary == null ? "" : latestReportSummary;
            this.reportCount = reportCount;
        }

        public static TrendBundle empty() {
            return new TrendBundle(Collections.<IndicatorTrendItemDto>emptyList(), "", null, "", 0);
        }

        public List<IndicatorTrendItemDto> getTrends() {
            return trends;
        }

        public String getPromptContext() {
            return promptContext;
        }

        public String getLatestRiskLevel() {
            return latestRiskLevel;
        }

        public String getLatestReportSummary() {
            return latestReportSummary;
        }

        public int getReportCount() {
            return reportCount;
        }

        public boolean hasData() {
            return !trends.isEmpty() || !latestReportSummary.isEmpty();
        }
    }
}
