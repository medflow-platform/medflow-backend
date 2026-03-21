package com.medflow.stockservice.dto;

import com.medflow.stockservice.entity.enums.ItemCategory;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class InventoryItemDTO {

    private Long id;

    @NotNull(message = "Hospital ID must not be null")
    private Long hospitalId;

    @NotBlank(message = "Item name is required")
    private String itemName;

    @NotNull(message = "Category is required")
    private ItemCategory category;

    @NotBlank(message = "SKU is required")
    private String sku;

    @NotNull(message = "Quantity must not be null")
    @Min(value = 0, message = "Quantity cannot be negative")
    private Integer quantityInStock;

    @NotNull(message = "Unit price must not be null")
    @Min(value = 0, message = "Unit price cannot be negative")
    private BigDecimal unitPrice;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
