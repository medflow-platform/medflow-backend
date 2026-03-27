package com.medflow.stockservice.service;

import com.medflow.stockservice.entity.StockRequest;
import java.util.List;

public interface StockRequestService {
    StockRequest create(StockRequest request);
    List<StockRequest> getAll();
    StockRequest getById(Long id);
    StockRequest update(Long id, StockRequest request);
    void delete(Long id);
}
