package com.restaurant.pos.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderDTO {
    private Long id;
    private Long customerId;
    private String customerName;
    private Long tableId;
    private Integer tableNumber;
    private Long staffId;
    private String staffName;
    private String status;
    private String orderType;
    private BigDecimal totalAmount;
    private String specialInstructions;
    private String paymentMethod;
    private List<OrderItemDTO> items;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
