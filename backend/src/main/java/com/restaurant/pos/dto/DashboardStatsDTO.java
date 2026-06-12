package com.restaurant.pos.dto;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DashboardStatsDTO {
    private long totalOrders;
    private long todayOrders;
    private BigDecimal todayRevenue;
    private BigDecimal totalRevenue;
    private long activeOrders;
    private long availableTables;
    private long occupiedTables;
    private long totalCustomers;
    private List<OrderDTO> recentOrders;
    private Map<String, Long> ordersByStatus;
    private List<Map<String, Object>> topSellingItems;
    private List<Map<String, Object>> hourlySales;
    private Map<String, Object> profitMarginStats;
}
