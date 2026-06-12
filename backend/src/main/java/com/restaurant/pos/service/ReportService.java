package com.restaurant.pos.service;

import com.restaurant.pos.model.Order;
import com.restaurant.pos.model.User;
import com.restaurant.pos.model.enums.OrderStatus;
import com.restaurant.pos.model.enums.TableStatus;
import com.restaurant.pos.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final PaymentRepository paymentRepository;
    private final RestaurantTableRepository tableRepository;
    private final UserRepository userRepository;

    public Map<String, Object> getDailySalesReport(LocalDate date) {
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.atTime(23, 59, 59);

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("date", date.toString());
        report.put("totalOrders", orderRepository.countByDateRange(start, end));
        report.put("totalRevenue", orderRepository.sumRevenueByDateRange(start, end));
        report.put("paymentBreakdown", paymentRepository.getPaymentMethodBreakdown(start, end));
        report.put("topItems", orderItemRepository.findTopSellingItems(start, end));

        return report;
    }

    public Map<String, Object> getMonthlyRevenueReport(int year, int month) {
        LocalDate startDate = LocalDate.of(year, month, 1);
        LocalDate endDate = startDate.plusMonths(1).minusDays(1);
        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.atTime(23, 59, 59);

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("year", year);
        report.put("month", month);
        report.put("totalOrders", orderRepository.countByDateRange(start, end));
        report.put("totalRevenue", orderRepository.sumRevenueByDateRange(start, end));

        List<Map<String, Object>> dailyBreakdown = new ArrayList<>();
        for (LocalDate d = startDate; !d.isAfter(endDate); d = d.plusDays(1)) {
            LocalDateTime dayStart = d.atStartOfDay();
            LocalDateTime dayEnd = d.atTime(23, 59, 59);
            Map<String, Object> day = new LinkedHashMap<>();
            day.put("date", d.toString());
            day.put("orders", orderRepository.countByDateRange(dayStart, dayEnd));
            day.put("revenue", orderRepository.sumRevenueByDateRange(dayStart, dayEnd));
            dailyBreakdown.add(day);
        }
        report.put("dailyBreakdown", dailyBreakdown);

        return report;
    }

    public List<Map<String, Object>> getTopSellingItems(LocalDate startDate, LocalDate endDate) {
        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.atTime(23, 59, 59);

        List<Object[]> items = orderItemRepository.findTopSellingItems(start, end);
        List<Map<String, Object>> result = new ArrayList<>();

        for (Object[] row : items) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("name", row[0]);
            map.put("itemName", row[0]);
            map.put("quantity", row[1]);
            map.put("revenue", row[2]);
            result.add(map);
        }

        return result;
    }

    public Map<String, Object> getOrdersSummary(LocalDate startDate, LocalDate endDate) {
        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.atTime(23, 59, 59);

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalOrders", orderRepository.countByDateRange(start, end));
        summary.put("totalRevenue", orderRepository.sumRevenueByDateRange(start, end));

        List<Order> orders = orderRepository.findByCreatedAtBetween(start, end);
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (OrderStatus status : OrderStatus.values()) {
            byStatus.put(status.name(), orders.stream().filter(o -> o.getStatus() == status).count());
        }
        summary.put("ordersByStatus", byStatus);

        return summary;
    }

    public Map<String, Object> getTableOccupancyReport() {
        Map<String, Object> report = new LinkedHashMap<>();
        long total = tableRepository.count();
        long available = tableRepository.findByStatus(TableStatus.AVAILABLE).size();
        long occupied = tableRepository.findByStatus(TableStatus.OCCUPIED).size();
        long reserved = tableRepository.findByStatus(TableStatus.RESERVED).size();
        long maintenance = tableRepository.findByStatus(TableStatus.MAINTENANCE).size();

        report.put("totalTables", total);
        report.put("available", available);
        report.put("occupied", occupied);
        report.put("reserved", reserved);
        report.put("maintenance", maintenance);
        report.put("occupancyRate", total > 0 ? (double) occupied / total * 100 : 0);

        return report;
    }

    public List<Map<String, Object>> getStaffPerformance(LocalDate startDate, LocalDate endDate) {
        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.atTime(23, 59, 59);

        List<User> staff = userRepository.findAll().stream()
                .filter(u -> !u.getRole().getName().equals("CUSTOMER"))
                .toList();

        List<Order> allOrders = orderRepository.findByCreatedAtBetween(start, end);
        List<Map<String, Object>> performance = new ArrayList<>();

        for (User s : staff) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("name", s.getFullName());
            entry.put("role", s.getRole().getName());
            long ordersHandled = allOrders.stream()
                    .filter(o -> o.getStaff() != null && o.getStaff().getId().equals(s.getId()))
                    .count();
            entry.put("ordersHandled", ordersHandled);
            performance.add(entry);
        }

        return performance;
    }
}
