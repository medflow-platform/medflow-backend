package com.medflow.stockservice.service;

import com.medflow.stockservice.dto.InventoryItemDTO;
import com.medflow.stockservice.dto.StockTransactionDTO;

import java.util.List;

public interface StockService {
    InventoryItemDTO addItem(InventoryItemDTO itemDTO);
    InventoryItemDTO updateItem(Long id, InventoryItemDTO itemDTO);
    InventoryItemDTO getItemById(Long id);
    List<InventoryItemDTO> getItemsByHospitalId(Long hospitalId);
    
    StockTransactionDTO recordTransaction(StockTransactionDTO transactionDTO);
    List<StockTransactionDTO> getTransactionsByItemId(Long itemId);
}
