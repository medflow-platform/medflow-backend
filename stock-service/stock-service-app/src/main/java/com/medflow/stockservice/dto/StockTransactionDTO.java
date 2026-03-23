package com.medflow.stockservice.dto;

import com.medflow.stockservice.entity.enums.TransactionType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class StockTransactionDTO {

    private Long id;

    @NotNull(message = "Item ID must not be null")
    private Long itemId;

    @NotNull(message = "Transaction type is required")
    private TransactionType transactionType;

    @NotNull(message = "Quantity must not be null")
    @Min(value = 1, message = "Quantity must be at least 1")
    private Integer quantity;

    @NotNull(message = "Performed By ID must not be null")
    private Long performedById;

    private LocalDateTime transactionDate;
}
