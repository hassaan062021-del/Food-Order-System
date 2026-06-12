package com.restaurant.pos.service;

import com.restaurant.pos.dto.DashboardStatsDTO;
import com.restaurant.pos.dto.OrderDTO;
import com.restaurant.pos.model.enums.OrderStatus;
import com.restaurant.pos.model.enums.TableStatus;
import com.restaurant.pos.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final RestaurantTableRepository tableRepository;
    private final CustomerRepository customerRepository;
    private final OrderService orderService;

    public DashboardStatsDTO getDashboardStats() {
        return getDashboardStats(null);
    }

    public DashboardStatsDTO getDashboardStats(Long branchId) {
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime todayEnd = LocalDate.now().atTime(23, 59, 59);
        LocalDateTime monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay();

        long totalOrders;
        long todayOrders;
        BigDecimal todayRevenue;
        BigDecimal totalRevenue;
        long activeOrders;
        long availableTables;
        long occupiedTables;
        List<OrderDTO> recentOrders;
        List<Map<String, Object>> topSellingItems;

        List<OrderStatus> activeStatuses = Arrays.asList(
                OrderStatus.PENDING, OrderStatus.CONFIRMED,
                OrderStatus.PREPARING, OrderStatus.READY, OrderStatus.SERVED
        );

        if (branchId != null) {
            totalOrders = orderRepository.findByBranchIdOrderByCreatedAtDesc(branchId).size();
            todayOrders = orderRepository.countByBranchIdAndDateRange(branchId, todayStart, todayEnd);
            todayRevenue = orderRepository.sumRevenueByBranchIdAndDateRange(branchId, todayStart, todayEnd);
            totalRevenue = orderRepository.sumRevenueByBranchIdAndDateRange(branchId, monthStart, todayEnd);

            activeOrders = orderRepository.findByBranchIdOrderByCreatedAtDesc(branchId).stream()
                    .filter(o -> activeStatuses.contains(o.getStatus()))
                    .count();

            availableTables = tableRepository.findByStatusAndBranchId(TableStatus.AVAILABLE, branchId).size();
            occupiedTables = tableRepository.findByStatusAndBranchId(TableStatus.OCCUPIED, branchId).size();

            recentOrders = orderRepository.findByBranchIdOrderByCreatedAtDesc(branchId).stream()
                    .limit(10)
                    .map(orderService::toDTO)
                    .collect(Collectors.toList());

            List<Object[]> topItems = orderItemRepository.findTopSellingItemsByBranch(branchId, todayStart, todayEnd);
            topSellingItems = topItems.stream()
                    .limit(10)
                    .map(row -> {
                        Map<String, Object> map = new HashMap<>();
                        map.put("name", row[0]);
                        map.put("itemName", row[0]);
                        map.put("quantity", row[1]);
                        map.put("revenue", row[2]);
                        return map;
                    })
                    .collect(Collectors.toList());
        } else {
            totalOrders = orderRepository.count();
            todayOrders = orderRepository.countByDateRange(todayStart, todayEnd);
            todayRevenue = orderRepository.sumRevenueByDateRange(todayStart, todayEnd);
            totalRevenue = orderRepository.sumRevenueByDateRange(monthStart, todayEnd);

            activeOrders = orderRepository.findByStatusIn(activeStatuses).size();
            availableTables = tableRepository.findByStatus(TableStatus.AVAILABLE).size();
            occupiedTables = tableRepository.findByStatus(TableStatus.OCCUPIED).size();

            recentOrders = orderRepository.findAllByOrderByCreatedAtDesc().stream()
                    .limit(10)
                    .map(orderService::toDTO)
                    .collect(Collectors.toList());

            List<Object[]> topItems = orderItemRepository.findTopSellingItems(todayStart, todayEnd);
            topSellingItems = topItems.stream()
                    .limit(10)
                    .map(row -> {
                        Map<String, Object> map = new HashMap<>();
                        map.put("name", row[0]);
                        map.put("itemName", row[0]);
                        map.put("quantity", row[1]);
                        map.put("revenue", row[2]);
                        return map;
                    })
                    .collect(Collectors.toList());
        }

        long totalCustomers = customerRepository.count();

        Map<String, Long> ordersByStatus = new HashMap<>();
        for (OrderStatus status : OrderStatus.values()) {
            long count = (branchId != null)
                ? orderRepository.findByBranchIdOrderByCreatedAtDesc(branchId).stream().filter(o -> o.getStatus() == status).count()
                : orderRepository.findByStatus(status).size();
            ordersByStatus.put(status.name(), count);
        }

        // Hourly Sales calculation
        List<com.restaurant.pos.model.Order> todayOrdersList = orderRepository.findByCreatedAtBetween(todayStart, todayEnd);
        Map<Integer, Long> hourlyCounts = new HashMap<>();
        Map<Integer, BigDecimal> hourlyRevenue = new HashMap<>();
        for (int i = 0; i < 24; i++) {
            hourlyCounts.put(i, 0L);
            hourlyRevenue.put(i, BigDecimal.ZERO);
        }
        for (com.restaurant.pos.model.Order o : todayOrdersList) {
            if (branchId != null && !branchId.equals(o.getBranch().getId())) {
                continue;
            }
            int hour = o.getCreatedAt().getHour();
            hourlyCounts.put(hour, hourlyCounts.get(hour) + 1);
            if (o.getStatus() == OrderStatus.COMPLETED) {
                hourlyRevenue.put(hour, hourlyRevenue.get(hour).add(o.getTotalAmount()));
            }
        }
        List<Map<String, Object>> hourlySalesList = new ArrayList<>();
        for (int i = 0; i < 24; i++) {
            Map<String, Object> map = new HashMap<>();
            map.put("hour", i);
            map.put("orderCount", hourlyCounts.get(i));
            map.put("revenue", hourlyRevenue.get(i));
            hourlySalesList.add(map);
        }

        // Profit Margins calculation
        BigDecimal marginRevenue = todayOrdersList.stream()
                .filter(o -> o.getStatus() == OrderStatus.COMPLETED && (branchId == null || branchId.equals(o.getBranch().getId())))
                .map(com.restaurant.pos.model.Order::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal estimatedCost = marginRevenue.multiply(new BigDecimal("0.40")).setScale(2, java.math.RoundingMode.HALF_UP);
        BigDecimal netProfit = marginRevenue.subtract(estimatedCost);
        double profitMarginPercent = marginRevenue.compareTo(BigDecimal.ZERO) > 0 
                ? netProfit.divide(marginRevenue, 4, java.math.RoundingMode.HALF_UP).multiply(new BigDecimal("100")).doubleValue() 
                : 0.0;

        Map<String, Object> margins = new HashMap<>();
        margins.put("revenue", marginRevenue);
        margins.put("cost", estimatedCost);
        margins.put("profit", netProfit);
        margins.put("marginPercent", profitMarginPercent);

        return DashboardStatsDTO.builder()
                .totalOrders(totalOrders)
                .todayOrders(todayOrders)
                .todayRevenue(todayRevenue != null ? todayRevenue : BigDecimal.ZERO)
                .totalRevenue(totalRevenue != null ? totalRevenue : BigDecimal.ZERO)
                .activeOrders(activeOrders)
                .availableTables(availableTables)
                .occupiedTables(occupiedTables)
                .totalCustomers(totalCustomers)
                .recentOrders(recentOrders)
                .ordersByStatus(ordersByStatus)
                .topSellingItems(topSellingItems)
                .hourlySales(hourlySalesList)
                .profitMarginStats(margins)
                .build();
    }

    public List<Map<String, Object>> getTopSellingItems(String period) {
        return getTopSellingItems(null, period);
    }

    public List<Map<String, Object>> getTopSellingItems(Long branchId, String period) {
        LocalDateTime start;
        LocalDateTime end = LocalDate.now().atTime(23, 59, 59);

        if ("week".equalsIgnoreCase(period)) {
            start = LocalDate.now().minusDays(LocalDate.now().getDayOfWeek().getValue() - 1).atStartOfDay();
        } else if ("month".equalsIgnoreCase(period)) {
            start = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        } else {
            start = LocalDate.now().atStartOfDay();
        }

        List<Object[]> topItems = (branchId != null)
                ? orderItemRepository.findTopSellingItemsByBranch(branchId, start, end)
                : orderItemRepository.findTopSellingItems(start, end);

        return topItems.stream()
                .limit(10)
                .map(row -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("name", row[0]);
                    map.put("itemName", row[0]);
                    map.put("quantity", row[1]);
                    map.put("revenue", row[2]);
                    return map;
                })
                .collect(Collectors.toList());
    }
}
