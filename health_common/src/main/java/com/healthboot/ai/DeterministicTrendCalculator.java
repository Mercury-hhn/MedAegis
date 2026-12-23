package com.healthboot.ai;

import com.healthboot.dto.IndicatorTrendItemDto;
import com.healthboot.pojo.HealthReport;
import com.healthboot.pojo.HealthReportItem;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 代码侧确定性多期体检指标趋势计算器（严禁让 LLM 自行做数值加减与对比）。
 * 给定最近 N 期报告（默认 2–3 期）及指标项，使用 BigDecimal 精确计算：
 * - 最新值 / 上一期值 / 精确差值 delta；
 * - 变化方向：UP / DOWN / STABLE / FIRST_RECORD；
 * - 临床健康管理状态：PERSISTENT_ABNORMAL / RECOVERED / NEW_ABNORMAL / NORMAL。
 */
public class DeterministicTrendCalculator {

    private static final BigDecimal STABLE_EPSILON = new BigDecimal("0.01");

    public List<IndicatorTrendItemDto> computeTrends(List<HealthReport> recentReports,
                                                     Map<Integer, List<HealthReportItem>> itemsByReportId) {
        if (recentReports == null || recentReports.isEmpty() || itemsByReportId == null || itemsByReportId.isEmpty()) {
            return Collections.emptyList();
        }

        // 按报告日期升序排序（旧 -> 新）
        List<HealthReport> ordered = new ArrayList<>(recentReports);
        Collections.sort(ordered, new Comparator<HealthReport>() {
            @Override
            public int compare(HealthReport a, HealthReport b) {
                long ta = a.getReportDate() == null ? 0L : a.getReportDate().getTime();
                long tb = b.getReportDate() == null ? 0L : b.getReportDate().getTime();
                int cmp = Long.compare(ta, tb);
                if (cmp != 0) {
                    return cmp;
                }
                int ia = a.getId() == null ? 0 : a.getId();
                int ib = b.getId() == null ? 0 : b.getId();
                return Integer.compare(ia, ib);
            }
        });

        Map<String, List<Point>> grouped = new LinkedHashMap<>();
        for (HealthReport report : ordered) {
            if (report == null || report.getId() == null) {
                continue;
            }
            List<HealthReportItem> items = itemsByReportId.get(report.getId());
            if (items == null || items.isEmpty()) {
                continue;
            }
            String dateStr = formatDate(report.getReportDate());
            for (HealthReportItem item : items) {
                if (item == null || item.getValueNum() == null) {
                    continue;
                }
                String key = normalizeCode(item.getIndicatorCode(), item.getIndicatorName());
                if (key.isEmpty()) {
                    continue;
                }
                List<Point> points = grouped.get(key);
                if (points == null) {
                    points = new ArrayList<>();
                    grouped.put(key, points);
                }
                points.add(new Point(dateStr, item));
            }
        }

        List<IndicatorTrendItemDto> result = new ArrayList<>();
        for (Map.Entry<String, List<Point>> entry : grouped.entrySet()) {
            List<Point> points = entry.getValue();
            if (points == null || points.isEmpty()) {
                continue;
            }
            Point latest = points.get(points.size() - 1);
            Point previous = points.size() >= 2 ? points.get(points.size() - 2) : null;

            IndicatorTrendItemDto dto = new IndicatorTrendItemDto();
            dto.setIndicatorCode(entry.getKey());
            dto.setIndicatorName(safeText(latest.item.getIndicatorName(), entry.getKey()));
            dto.setUnit(safeText(latest.item.getUnit(), ""));
            dto.setLatestDate(latest.dateStr);
            BigDecimal latestBd = BigDecimal.valueOf(latest.item.getValueNum()).setScale(2, RoundingMode.HALF_UP);
            dto.setLatestValue(latestBd.doubleValue());
            dto.setRefRange(formatRefRange(latest.item.getRefMin(), latest.item.getRefMax(), dto.getUnit()));
            dto.setTotalCount(points.size());

            int abnormalCount = 0;
            for (Point p : points) {
                if (isAbnormal(p.item)) {
                    abnormalCount++;
                }
            }
            dto.setAbnormalCount(abnormalCount);

            boolean latestAbnormal = isAbnormal(latest.item);
            if (previous == null) {
                dto.setDirection(IndicatorTrendItemDto.DIR_FIRST_RECORD);
                dto.setDelta(0.0);
                dto.setStatus(latestAbnormal ? IndicatorTrendItemDto.STATUS_NEW_ABNORMAL : IndicatorTrendItemDto.STATUS_NORMAL);
            } else {
                dto.setPreviousDate(previous.dateStr);
                BigDecimal prevBd = BigDecimal.valueOf(previous.item.getValueNum()).setScale(2, RoundingMode.HALF_UP);
                dto.setPreviousValue(prevBd.doubleValue());
                BigDecimal deltaBd = latestBd.subtract(prevBd).setScale(2, RoundingMode.HALF_UP);
                dto.setDelta(deltaBd.doubleValue());

                if (deltaBd.abs().compareTo(STABLE_EPSILON) < 0) {
                    dto.setDirection(IndicatorTrendItemDto.DIR_STABLE);
                } else if (deltaBd.compareTo(BigDecimal.ZERO) > 0) {
                    dto.setDirection(IndicatorTrendItemDto.DIR_UP);
                } else {
                    dto.setDirection(IndicatorTrendItemDto.DIR_DOWN);
                }

                boolean prevAbnormal = isAbnormal(previous.item);
                if (latestAbnormal && (prevAbnormal || abnormalCount >= 2)) {
                    dto.setStatus(IndicatorTrendItemDto.STATUS_PERSISTENT_ABNORMAL);
                } else if (!latestAbnormal && prevAbnormal) {
                    dto.setStatus(IndicatorTrendItemDto.STATUS_RECOVERED);
                } else if (latestAbnormal) {
                    dto.setStatus(IndicatorTrendItemDto.STATUS_NEW_ABNORMAL);
                } else {
                    dto.setStatus(IndicatorTrendItemDto.STATUS_NORMAL);
                }
            }

            dto.setSummary(buildSummarySentence(dto));
            result.add(dto);
        }

        // 优先把持续超标、新发异常、恢复正常排在前面
        Collections.sort(result, new Comparator<IndicatorTrendItemDto>() {
            @Override
            public int compare(IndicatorTrendItemDto a, IndicatorTrendItemDto b) {
                return Integer.compare(statusPriority(a.getStatus()), statusPriority(b.getStatus()));
            }
        });
        return result;
    }

    public String formatPromptContext(List<IndicatorTrendItemDto> trends) {
        if (trends == null || trends.isEmpty()) {
            return "无多期历史体检指标数据。";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("以下为后端代码精确计算的会员近多期体检指标趋势（严禁篡改数值与差值）：\n");
        for (int i = 0; i < trends.size(); i++) {
            IndicatorTrendItemDto t = trends.get(i);
            sb.append(i + 1).append(". ").append(t.getSummary()).append('\n');
        }
        return sb.toString().trim();
    }

    private int statusPriority(String status) {
        if (IndicatorTrendItemDto.STATUS_PERSISTENT_ABNORMAL.equals(status)) {
            return 0;
        }
        if (IndicatorTrendItemDto.STATUS_NEW_ABNORMAL.equals(status)) {
            return 1;
        }
        if (IndicatorTrendItemDto.STATUS_RECOVERED.equals(status)) {
            return 2;
        }
        return 3;
    }

    private String buildSummarySentence(IndicatorTrendItemDto dto) {
        String unitSuffix = dto.getUnit() == null || dto.getUnit().isEmpty() ? "" : (" " + dto.getUnit());
        String statusLabel = translateStatus(dto.getStatus());
        StringBuilder sb = new StringBuilder();
        sb.append(dto.getIndicatorName()).append("（").append(dto.getIndicatorCode()).append("）");
        if (dto.getPreviousValue() == null) {
            sb.append("：").append(dto.getLatestDate()).append(" 首次记录 ")
                    .append(formatNum(dto.getLatestValue())).append(unitSuffix);
        } else {
            String dirLabel = translateDirection(dto.getDirection());
            String sign = dto.getDelta() > 0 ? "+" : "";
            sb.append("：由 ").append(dto.getPreviousDate()).append(" 的 ").append(formatNum(dto.getPreviousValue()))
                    .append(" 变化至 ").append(dto.getLatestDate()).append(" 的 ").append(formatNum(dto.getLatestValue()))
                    .append(unitSuffix)
                    .append("（").append(dirLabel).append(" ").append(sign).append(formatNum(dto.getDelta())).append(unitSuffix).append("）");
        }
        if (dto.getRefRange() != null && !dto.getRefRange().isEmpty()) {
            sb.append("，参考范围 ").append(dto.getRefRange());
        }
        sb.append("，状态：").append(statusLabel);
        if (dto.getTotalCount() != null && dto.getTotalCount() > 1) {
            sb.append("（近").append(dto.getTotalCount()).append("期异常").append(dto.getAbnormalCount()).append("次）");
        }
        return sb.toString();
    }

    private String translateDirection(String dir) {
        if (IndicatorTrendItemDto.DIR_UP.equals(dir)) {
            return "上升";
        }
        if (IndicatorTrendItemDto.DIR_DOWN.equals(dir)) {
            return "下降";
        }
        if (IndicatorTrendItemDto.DIR_STABLE.equals(dir)) {
            return "持平";
        }
        return "首次记录";
    }

    private String translateStatus(String status) {
        if (IndicatorTrendItemDto.STATUS_PERSISTENT_ABNORMAL.equals(status)) {
            return "持续超标";
        }
        if (IndicatorTrendItemDto.STATUS_RECOVERED.equals(status)) {
            return "恢复正常";
        }
        if (IndicatorTrendItemDto.STATUS_NEW_ABNORMAL.equals(status)) {
            return "新发异常";
        }
        return "持续正常";
    }

    private boolean isAbnormal(HealthReportItem item) {
        if (item.getIsAbnormal() != null) {
            return item.getIsAbnormal() == 1;
        }
        if (item.getValueNum() == null) {
            return false;
        }
        if (item.getRefMin() != null && item.getValueNum() < item.getRefMin()) {
            return true;
        }
        return item.getRefMax() != null && item.getValueNum() > item.getRefMax();
    }

    private String formatRefRange(Double min, Double max, String unit) {
        if (min == null && max == null) {
            return "";
        }
        String u = (unit == null || unit.isEmpty()) ? "" : (" " + unit);
        if (min != null && max != null) {
            return formatNum(min) + "~" + formatNum(max) + u;
        }
        if (max != null) {
            return "<=" + formatNum(max) + u;
        }
        return ">=" + formatNum(min) + u;
    }

    private String formatNum(Double val) {
        if (val == null) {
            return "-";
        }
        return BigDecimal.valueOf(val).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    private String formatDate(Date date) {
        if (date == null) {
            return "未知日期";
        }
        return new SimpleDateFormat("yyyy-MM-dd").format(date);
    }

    private String normalizeCode(String code, String name) {
        if (code != null && !code.trim().isEmpty()) {
            return code.trim().toUpperCase();
        }
        if (name != null && !name.trim().isEmpty()) {
            return name.trim().toUpperCase();
        }
        return "";
    }

    private String safeText(String val, String fallback) {
        if (val == null || val.trim().isEmpty()) {
            return fallback;
        }
        return val.trim();
    }

    private static final class Point {
        final String dateStr;
        final HealthReportItem item;

        Point(String dateStr, HealthReportItem item) {
            this.dateStr = dateStr;
            this.item = item;
        }
    }
}
