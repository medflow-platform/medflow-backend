package com.medflow.stockservice.service.impl;

import com.medflow.stockservice.dto.InventoryItemDTO;
import com.medflow.stockservice.dto.StockTransactionDTO;
import com.medflow.stockservice.entity.InventoryItem;
import com.medflow.stockservice.entity.StockTransaction;
import com.medflow.stockservice.entity.enums.TransactionType;
import com.medflow.stockservice.exception.ResourceNotFoundException;
import com.medflow.stockservice.repository.InventoryItemRepository;
import com.medflow.stockservice.repository.StockTransactionRepository;
import com.medflow.stockservice.service.StockService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StockServiceImpl implements StockService {

    private final InventoryItemRepository itemRepository;
    private final StockTransactionRepository transactionRepository;

    @Override
    @Transactional
    public InventoryItemDTO addItem(InventoryItemDTO dto) {
        InventoryItem item = InventoryItem.builder()
                .hospitalId(dto.getHospitalId())
                .itemName(dto.getItemName())
                .category(dto.getCategory())
                .sku(dto.getSku())
                .quantityInStock(dto.getQuantityInStock())
                .unitPrice(dto.getUnitPrice())
                .build();
                
        return mapItemToDTO(itemRepository.save(item));
    }

    @Override
    @Transactional
    public InventoryItemDTO updateItem(Long id, InventoryItemDTO dto) {
        InventoryItem item = itemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found with id: " + id));
                
        item.setItemName(dto.getItemName());
        item.setCategory(dto.getCategory());
        item.setSku(dto.getSku());
        item.setQuantityInStock(dto.getQuantityInStock());
        item.setUnitPrice(dto.getUnitPrice());
        
        return mapItemToDTO(itemRepository.save(item));
    }

    @Override
    public InventoryItemDTO getItemById(Long id) {
        InventoryItem item = itemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found with id: " + id));
        return mapItemToDTO(item);
    }

    @Override
    public List<InventoryItemDTO> getItemsByHospitalId(Long hospitalId) {
        return itemRepository.findByHospitalId(hospitalId).stream()
                .map(this::mapItemToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public StockTransactionDTO recordTransaction(StockTransactionDTO dto) {
        InventoryItem item = itemRepository.findById(dto.getItemId())
                .orElseThrow(() -> new ResourceNotFoundException("Item not found with id: " + dto.getItemId()));
                
        if (dto.getTransactionType() == TransactionType.OUT) {
            if (item.getQuantityInStock() < dto.getQuantity()) {
                throw new IllegalArgumentException("Insufficient stock for item: " + item.getItemName());
            }
            item.setQuantityInStock(item.getQuantityInStock() - dto.getQuantity());
        } else {
            item.setQuantityInStock(item.getQuantityInStock() + dto.getQuantity());
        }
        
        itemRepository.save(item);
        
        StockTransaction transaction = StockTransaction.builder()
                .item(item)
                .transactionType(dto.getTransactionType())
                .quantity(dto.getQuantity())
                .performedById(dto.getPerformedById())
                .transactionDate(dto.getTransactionDate() != null ? dto.getTransactionDate() : LocalDateTime.now())
                .build();
                
        return mapTransactionToDTO(transactionRepository.save(transaction));
    }

    @Override
    public List<StockTransactionDTO> getTransactionsByItemId(Long itemId) {
        return transactionRepository.findByItem_Id(itemId).stream()
                .map(this::mapTransactionToDTO)
                .collect(Collectors.toList());
    }

    private InventoryItemDTO mapItemToDTO(InventoryItem i) {
        InventoryItemDTO dto = new InventoryItemDTO();
        dto.setId(i.getId());
        dto.setHospitalId(i.getHospitalId());
        dto.setItemName(i.getItemName());
        dto.setCategory(i.getCategory());
        dto.setSku(i.getSku());
        dto.setQuantityInStock(i.getQuantityInStock());
        dto.setUnitPrice(i.getUnitPrice());
        dto.setCreatedAt(i.getCreatedAt());
        dto.setUpdatedAt(i.getUpdatedAt());
        return dto;
    }

    private StockTransactionDTO mapTransactionToDTO(StockTransaction t) {
        StockTransactionDTO dto = new StockTransactionDTO();
        dto.setId(t.getId());
        dto.setItemId(t.getItem().getId());
        dto.setTransactionType(t.getTransactionType());
        dto.setQuantity(t.getQuantity());
        dto.setPerformedById(t.getPerformedById());
        dto.setTransactionDate(t.getTransactionDate());
        return dto;
    }
}
