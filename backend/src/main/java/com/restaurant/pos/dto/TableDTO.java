package com.restaurant.pos.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TableDTO {
    private Long id;
    private Integer tableNumber;
    private Integer capacity;
    private String status;
    private Long mergedWithId;
    private String zone;
    private Long currentOrderId;
    private Long branchId;
}
