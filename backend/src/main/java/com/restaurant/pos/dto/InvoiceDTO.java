package com.restaurant.pos.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InvoiceDTO {
    private Long id;
    private Long orderId;
    private BigDecimal subtotal;
    private BigDecimal taxAmount;
    private BigDecimal discount;
    private BigDecimal total;
    private BigDecimal taxRate;
    private String pdfPath;
    private LocalDateTime generatedAt;
    private OrderDTO order;
    private List<PaymentDTO> payments;
}
