package com.restaurant.pos.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IngredientDTO {
    private Long id;
    private String name;
    private BigDecimal stockQuantity;
    private String unit;
    private BigDecimal minStockLevel;
    private Long branchId;
}
