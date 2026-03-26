package com.medflow.stockservice.service.impl;

import com.medflow.stockservice.entity.StockRequest;
import com.medflow.stockservice.repository.StockRequestRepository;
import com.medflow.stockservice.service.StockRequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StockRequestServiceImpl implements StockRequestService {

    private final StockRequestRepository repository;

    @Override
    public StockRequest create(StockRequest request) {
        request.setRequestDate(LocalDateTime.now());
        return repository.save(request);
    }

    @Override
    public List<StockRequest> getAll() {
        return repository.findAll();
    }
}
