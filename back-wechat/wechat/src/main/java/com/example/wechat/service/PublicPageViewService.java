package com.example.wechat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.wechat.entity.PublicPageViewDaily;
import com.example.wechat.mapper.PublicPageViewDailyMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class PublicPageViewService {

    public static final Set<String> PAGE_KEYS = Set.of(
            "taicangStation", "taicangSouthStation", "parking204", "workNotice", "learnDriving",
            "repairCar", "rentCar", "emergencyPhone", "lostProperty");
    private static final Map<String, String> PAGE_NAMES = Map.of(
            "taicangStation", "太仓站总览", "taicangSouthStation", "太仓南站总览",
            "parking204", "204国道服务区", "workNotice", "水运公告", "learnDriving", "我要学车",
            "repairCar", "我要修车", "rentCar", "我要租车", "emergencyPhone", "应急电话查询",
            "lostProperty", "失物招领公示");

    private final PublicPageViewDailyMapper mapper;

    public PublicPageViewService(PublicPageViewDailyMapper mapper) {
        this.mapper = mapper;
    }

    public synchronized boolean recordView(String pageKey) {
        if (!PAGE_KEYS.contains(pageKey)) return false;
        LocalDate today = LocalDate.now();
        PublicPageViewDaily existing = mapper.selectOne(new LambdaQueryWrapper<PublicPageViewDaily>()
                .eq(PublicPageViewDaily::getStatisticDate, today)
                .eq(PublicPageViewDaily::getPageKey, pageKey));
        LocalDateTime now = LocalDateTime.now();
        if (existing == null) {
            PublicPageViewDaily record = new PublicPageViewDaily();
            record.setStatisticDate(today);
            record.setPageKey(pageKey);
            record.setViewCount(1L);
            record.setCreatedAt(now);
            record.setUpdatedAt(now);
            mapper.insert(record);
        } else {
            existing.setViewCount((existing.getViewCount() == null ? 0 : existing.getViewCount()) + 1);
            existing.setUpdatedAt(now);
            mapper.updateById(existing);
        }
        return true;
    }

    public Map<String, Object> trend(String pageKey, String period, LocalDate startDate, LocalDate endDate) {
        if (!PAGE_KEYS.contains(pageKey)) return Map.of();
        boolean monthly = "month".equalsIgnoreCase(period);
        LocalDate defaultStart = monthly ? YearMonth.now().minusMonths(11).atDay(1) : LocalDate.now().minusDays(29);
        LocalDate start = startDate == null ? defaultStart : startDate;
        LocalDate end = endDate == null ? LocalDate.now() : endDate;
        if (start.isAfter(end)) return Map.of();
        List<PublicPageViewDaily> records = mapper.selectList(new LambdaQueryWrapper<PublicPageViewDaily>()
                .eq(PublicPageViewDaily::getPageKey, pageKey)
                .ge(PublicPageViewDaily::getStatisticDate, start)
                .le(PublicPageViewDaily::getStatisticDate, end)
                .orderByAsc(PublicPageViewDaily::getStatisticDate));
        Map<String, Long> values = new LinkedHashMap<>();
        for (PublicPageViewDaily record : records) {
            String label = monthly
                    ? YearMonth.from(record.getStatisticDate()).toString()
                    : record.getStatisticDate().toString();
            values.merge(label, record.getViewCount() == null ? 0L : record.getViewCount(), Long::sum);
        }

        List<Map<String, Object>> points = new ArrayList<>();
        if (monthly) {
            YearMonth cursor = YearMonth.from(start);
            YearMonth last = YearMonth.from(end);
            while (!cursor.isAfter(last)) {
                String label = cursor.toString();
                points.add(Map.of("label", label, "count", values.getOrDefault(label, 0L)));
                cursor = cursor.plusMonths(1);
            }
        } else {
            LocalDate cursor = start;
            while (!cursor.isAfter(end)) {
                String label = cursor.format(DateTimeFormatter.ISO_DATE);
                points.add(Map.of("label", label, "count", values.getOrDefault(label, 0L)));
                cursor = cursor.plusDays(1);
            }
        }
        long total = points.stream().mapToLong(point -> ((Number) point.get("count")).longValue()).sum();
        return Map.of("pageKey", pageKey, "period", monthly ? "month" : "day", "totalViews", total, "points", points);
    }

    public List<Map<String, Object>> dailyDetails(String pageKey, LocalDate startDate, LocalDate endDate) {
        if (!PAGE_KEYS.contains(pageKey) || startDate == null || endDate == null || startDate.isAfter(endDate)) {
            return List.of();
        }
        List<PublicPageViewDaily> records = mapper.selectList(new LambdaQueryWrapper<PublicPageViewDaily>()
                .eq(PublicPageViewDaily::getPageKey, pageKey)
                .ge(PublicPageViewDaily::getStatisticDate, startDate)
                .le(PublicPageViewDaily::getStatisticDate, endDate));
        Map<LocalDate, Long> values = new LinkedHashMap<>();
        records.forEach(record -> values.put(record.getStatisticDate(), record.getViewCount() == null ? 0L : record.getViewCount()));
        List<Map<String, Object>> details = new ArrayList<>();
        LocalDate cursor = startDate;
        while (!cursor.isAfter(endDate)) {
            details.add(Map.of("date", cursor.toString(), "count", values.getOrDefault(cursor, 0L)));
            cursor = cursor.plusDays(1);
        }
        return details;
    }

    public String pageName(String pageKey) {
        return PAGE_NAMES.getOrDefault(pageKey, "公众页面");
    }

    @Scheduled(cron = "0 40 3 * * *")
    public void removeExpiredRecords() {
        mapper.delete(new LambdaQueryWrapper<PublicPageViewDaily>()
                .lt(PublicPageViewDaily::getStatisticDate, LocalDate.now().minusMonths(12)));
    }
}
