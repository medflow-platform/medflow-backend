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

    @Override
    public StockRequest getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Request not found"));
    }

    @Override
    public StockRequest update(Long id, StockRequest request) {
        StockRequest existing = getById(id);

        if (request.getRequestStatus() != null) {
            existing.setRequestStatus(request.getRequestStatus());
        }

        if (request.getRequestPriority() != null) {
            existing.setRequestPriority(request.getRequestPriority());
        }

        if (request.getRequestComment() != null) {
            existing.setRequestComment(request.getRequestComment());
        }

        return repository.save(existing);
    }

    @Override
    public void delete(Long id) {
        repository.deleteById(id);
    }
}
