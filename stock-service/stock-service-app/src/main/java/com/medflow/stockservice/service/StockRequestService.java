package com.medflow.stockservice.service;

import com.medflow.stockservice.entity.StockRequest;
import java.util.List;

public interface StockRequestService {
    StockRequest create(StockRequest request);
    List<StockRequest> getAll();
}
