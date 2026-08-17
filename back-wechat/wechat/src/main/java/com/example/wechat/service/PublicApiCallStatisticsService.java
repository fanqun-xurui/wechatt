package com.example.wechat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.wechat.entity.PublicApiCallDaily;
import com.example.wechat.mapper.PublicApiCallDailyMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class PublicApiCallStatisticsService {

    private final PublicApiCallDailyMapper mapper;

    public PublicApiCallStatisticsService(PublicApiCallDailyMapper mapper) {
        this.mapper = mapper;
    }

    /** Records are aggregated by day so a public endpoint cannot grow the table once per request. */
    public synchronized void recordCall(String path, String method) {
        LocalDate today = LocalDate.now();
        LambdaQueryWrapper<PublicApiCallDaily> query = new LambdaQueryWrapper<PublicApiCallDaily>()
                .eq(PublicApiCallDaily::getStatisticDate, today)
                .eq(PublicApiCallDaily::getApiPath, path)
                .eq(PublicApiCallDaily::getHttpMethod, method);
        PublicApiCallDaily existing = mapper.selectOne(query);
        LocalDateTime now = LocalDateTime.now();
        if (existing == null) {
            PublicApiCallDaily record = new PublicApiCallDaily();
            record.setStatisticDate(today);
            record.setApiPath(path);
            record.setHttpMethod(method);
            record.setCallCount(1L);
            record.setCreatedAt(now);
            record.setUpdatedAt(now);
            mapper.insert(record);
            return;
        }
        existing.setCallCount((existing.getCallCount() == null ? 0 : existing.getCallCount()) + 1);
        existing.setUpdatedAt(now);
        mapper.updateById(existing);
    }

    public IPage<PublicApiCallDaily> page(int pageNum, int pageSize, LocalDate startDate, LocalDate endDate, String keyword) {
        LambdaQueryWrapper<PublicApiCallDaily> query = new LambdaQueryWrapper<PublicApiCallDaily>()
                .ge(startDate != null, PublicApiCallDaily::getStatisticDate, startDate)
                .le(endDate != null, PublicApiCallDaily::getStatisticDate, endDate)
                .orderByDesc(PublicApiCallDaily::getStatisticDate)
                .orderByDesc(PublicApiCallDaily::getCallCount);
        int current = Math.max(pageNum, 1);
        int size = Math.min(Math.max(pageSize, 1), 100);
        if (!StringUtils.hasText(keyword)) {
            IPage<PublicApiCallDaily> page = mapper.selectPage(new Page<>(current, size), query);
            page.getRecords().forEach(this::applyCatalogInfo);
            return page;
        }

        String normalizedKeyword = keyword.trim();
        List<PublicApiCallDaily> filtered = mapper.selectList(query).stream()
                .peek(this::applyCatalogInfo)
                .filter(record -> record.getApiName().contains(normalizedKeyword))
                .collect(Collectors.toList());
        int from = Math.min((current - 1) * size, filtered.size());
        int to = Math.min(from + size, filtered.size());
        Page<PublicApiCallDaily> page = new Page<>(current, size, filtered.size());
        page.setRecords(filtered.subList(from, to));
        return page;
    }

    private void applyCatalogInfo(PublicApiCallDaily record) {
        PublicApiCatalog.Info info = PublicApiCatalog.find(record.getApiPath());
        record.setApiName(info.name());
        record.setApiDescription(info.description());
    }

    public Map<String, Long> summary() {
        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDate yearStart = today.minusMonths(12).plusDays(1);
        List<PublicApiCallDaily> records = mapper.selectList(new LambdaQueryWrapper<PublicApiCallDaily>()
                .ge(PublicApiCallDaily::getStatisticDate, yearStart));
        long todayTotal = 0;
        long monthTotal = 0;
        long yearTotal = 0;
        for (PublicApiCallDaily record : records) {
            long count = record.getCallCount() == null ? 0 : record.getCallCount();
            yearTotal += count;
            if (!record.getStatisticDate().isBefore(monthStart)) monthTotal += count;
            if (record.getStatisticDate().equals(today)) todayTotal += count;
        }
        Map<String, Long> result = new LinkedHashMap<>();
        result.put("today", todayTotal);
        result.put("thisMonth", monthTotal);
        result.put("lastTwelveMonths", yearTotal);
        return result;
    }

    @Scheduled(cron = "0 20 3 * * *")
    public void removeExpiredRecords() {
        mapper.delete(new LambdaQueryWrapper<PublicApiCallDaily>()
                .lt(PublicApiCallDaily::getStatisticDate, LocalDate.now().minusMonths(12)));
    }
}
