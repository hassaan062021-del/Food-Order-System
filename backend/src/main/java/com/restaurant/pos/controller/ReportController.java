package com.restaurant.pos.controller;

import com.restaurant.pos.dto.ApiResponse;
import com.restaurant.pos.service.PdfService;
import com.restaurant.pos.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;
    private final PdfService pdfService;

    // ── Daily Sales ──
    @GetMapping("/daily-sales")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDailySales(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(ApiResponse.success(reportService.getDailySalesReport(date)));
    }

    @GetMapping("/daily-sales/pdf")
    public ResponseEntity<byte[]> downloadDailySalesPdf(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        byte[] pdf = pdfService.generateDailySalesReport(reportService.getDailySalesReport(date));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=daily-sales-" + date + ".pdf")
                .contentType(MediaType.APPLICATION_PDF).body(pdf);
    }

    // ── Monthly Revenue ──
    @GetMapping("/monthly-revenue")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getMonthlyRevenue(
            @RequestParam int year, @RequestParam int month) {
        return ResponseEntity.ok(ApiResponse.success(reportService.getMonthlyRevenueReport(year, month)));
    }

    @GetMapping("/monthly-revenue/pdf")
    public ResponseEntity<byte[]> downloadMonthlyRevenuePdf(@RequestParam int year, @RequestParam int month) {
        byte[] pdf = pdfService.generateMonthlyRevenueReport(reportService.getMonthlyRevenueReport(year, month));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=monthly-revenue-" + year + "-" + month + ".pdf")
                .contentType(MediaType.APPLICATION_PDF).body(pdf);
    }

    // ── Top Selling Items ──
    @GetMapping("/top-items")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getTopItems(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(ApiResponse.success(reportService.getTopSellingItems(startDate, endDate)));
    }

    @GetMapping("/top-items/pdf")
    public ResponseEntity<byte[]> downloadTopItemsPdf(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        byte[] pdf = pdfService.generateTopItemsReport(reportService.getTopSellingItems(startDate, endDate));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=top-items.pdf")
                .contentType(MediaType.APPLICATION_PDF).body(pdf);
    }

    // ── Orders Summary ──
    @GetMapping("/orders-summary")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getOrdersSummary(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(ApiResponse.success(reportService.getOrdersSummary(startDate, endDate)));
    }

    // ── Table Occupancy ──
    @GetMapping("/table-occupancy")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getTableOccupancy() {
        return ResponseEntity.ok(ApiResponse.success(reportService.getTableOccupancyReport()));
    }

    @GetMapping("/table-occupancy/pdf")
    public ResponseEntity<byte[]> downloadTableOccupancyPdf() {
        byte[] pdf = pdfService.generateTableOccupancyReport(reportService.getTableOccupancyReport());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=table-occupancy.pdf")
                .contentType(MediaType.APPLICATION_PDF).body(pdf);
    }

    // ── Staff Performance ──
    @GetMapping("/staff-performance")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getStaffPerformance(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(ApiResponse.success(reportService.getStaffPerformance(startDate, endDate)));
    }

    @GetMapping("/staff-performance/pdf")
    public ResponseEntity<byte[]> downloadStaffPerformancePdf(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        byte[] pdf = pdfService.generateStaffPerformanceReport(reportService.getStaffPerformance(startDate, endDate));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=staff-performance.pdf")
                .contentType(MediaType.APPLICATION_PDF).body(pdf);
    }
}
