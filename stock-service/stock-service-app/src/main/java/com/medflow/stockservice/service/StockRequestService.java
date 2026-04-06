package com.medflow.stockservice.service;

import com.medflow.stockservice.entity.StockRequest;
import com.medflow.stockservice.entity.enums.Region;

import java.util.List;
import java.util.UUID;

public interface StockRequestService {

    StockRequest create(StockRequest request, UUID userId);

    List<StockRequest> getAll();

    StockRequest getById(Long id);

    StockRequest update(Long id, StockRequest request);

    void delete(Long id);

    List<StockRequest> getMyRequests(UUID userId);

    List<StockRequest> getByRegion(Region region);

    StockRequest approveRequest(Long requestId, Long deliveryAgentId);

    StockRequest rejectRequest(Long requestId);
}
