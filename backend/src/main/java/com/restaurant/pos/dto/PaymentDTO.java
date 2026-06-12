package com.restaurant.pos.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentDTO {
    private Long id;
    private BigDecimal amount;
    private String method;
    private String status;
    private String transactionRef;
    private LocalDateTime paidAt;
}
