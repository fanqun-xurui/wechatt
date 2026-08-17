package com.example.wechat.controller;

import com.example.wechat.exception.Resp;
import com.example.wechat.service.PublicPageViewService;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/analytics")
public class DataAnalysisController {

    private final PublicPageViewService pageViewService;

    public DataAnalysisController(PublicPageViewService pageViewService) {
        this.pageViewService = pageViewService;
    }

    @GetMapping("/page-views/{pageKey}")
    public ResponseEntity<?> pageViewTrend(
            @PathVariable String pageKey,
            @RequestParam(defaultValue = "day") String period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        if (!"day".equalsIgnoreCase(period) && !"month".equalsIgnoreCase(period)) {
            return Resp.fail("period 仅支持 day 或 month");
        }
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            return Resp.fail("开始日期不能晚于结束日期");
        }
        Map<String, Object> trend = pageViewService.trend(pageKey, period, startDate, endDate);
        return trend.isEmpty() ? Resp.fail("不支持的页面标识") : Resp.ok(trend);
    }

    @GetMapping("/page-views/{pageKey}/export")
    public void exportPageViewDetails(
            @PathVariable String pageKey,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            HttpServletResponse response) throws IOException {
        LocalDate start = startDate == null ? LocalDate.now().minusDays(29) : startDate;
        LocalDate end = endDate == null ? LocalDate.now() : endDate;
        if (!PublicPageViewService.PAGE_KEYS.contains(pageKey) || start.isAfter(end)) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "无效的页面或日期范围");
            return;
        }

        String pageName = pageViewService.pageName(pageKey);
        List<Map<String, Object>> details = pageViewService.dailyDetails(pageKey, start, end);
        String filename = URLEncoder.encode(pageName + "访问量明细.xlsx", StandardCharsets.UTF_8).replace("+", "%20");
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + filename);
        response.setHeader("Cache-Control", "no-store");

        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            var sheet = workbook.createSheet("访问量明细");
            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);
            String[] headers = {"日期", "页面", "点击次数"};
            Row header = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }
            for (int i = 0; i < details.size(); i++) {
                Map<String, Object> detail = details.get(i);
                Row row = sheet.createRow(i + 1);
                row.createCell(0).setCellValue(String.valueOf(detail.get("date")));
                row.createCell(1).setCellValue(pageName);
                row.createCell(2).setCellValue(((Number) detail.get("count")).longValue());
            }
            sheet.setColumnWidth(0, 16 * 256);
            sheet.setColumnWidth(1, 24 * 256);
            sheet.setColumnWidth(2, 14 * 256);
            workbook.write(response.getOutputStream());
        }
    }
}
