package com.medflow.stockservice.controller;

import com.medflow.stockservice.dto.InventoryItemDTO;
import com.medflow.stockservice.dto.StockTransactionDTO;
import com.medflow.stockservice.service.StockService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/stock")
@RequiredArgsConstructor
public class StockController {

    private final StockService stockService;

    @PostMapping("/items")
    public ResponseEntity<InventoryItemDTO> addItem(@Valid @RequestBody InventoryItemDTO dto) {
        return new ResponseEntity<>(stockService.addItem(dto), HttpStatus.CREATED);
    }

    @PutMapping("/items/{id}")
    public ResponseEntity<InventoryItemDTO> updateItem(@PathVariable Long id, @Valid @RequestBody InventoryItemDTO dto) {
        return ResponseEntity.ok(stockService.updateItem(id, dto));
    }

    @GetMapping("/items/{id}")
    public ResponseEntity<InventoryItemDTO> getItemById(@PathVariable Long id) {
        return ResponseEntity.ok(stockService.getItemById(id));
    }

    @GetMapping("/items/hospital/{hospitalId}")
    public ResponseEntity<List<InventoryItemDTO>> getItemsByHospitalId(@PathVariable Long hospitalId) {
        return ResponseEntity.ok(stockService.getItemsByHospitalId(hospitalId));
    }

    @PostMapping("/transactions")
    public ResponseEntity<StockTransactionDTO> recordTransaction(@Valid @RequestBody StockTransactionDTO dto) {
        return new ResponseEntity<>(stockService.recordTransaction(dto), HttpStatus.CREATED);
    }

    @GetMapping("/items/{itemId}/transactions")
    public ResponseEntity<List<StockTransactionDTO>> getTransactionsByItemId(@PathVariable Long itemId) {
        return ResponseEntity.ok(stockService.getTransactionsByItemId(itemId));
    }
}
