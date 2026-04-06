package com.medflow.stockservice.service.impl;

import com.medflow.stockservice.entity.Delivery;
import com.medflow.stockservice.entity.StockRequest;
import com.medflow.stockservice.entity.enums.DeliveryStatus;
import com.medflow.stockservice.entity.enums.Region;
import com.medflow.stockservice.entity.enums.RequestStatus;
import com.medflow.stockservice.repository.StockRequestRepository;
import com.medflow.stockservice.service.StockRequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StockRequestServiceImpl implements StockRequestService {

    private final StockRequestRepository repository;

    @Override
    public StockRequest create(StockRequest request, UUID userId) {

        request.setPharmacistId(userId);
        request.setRequestDate(LocalDateTime.now());
        request.setRequestStatus(RequestStatus.PENDING);

        if (request.getRegion() == null) {
            throw new RuntimeException("Region is required");
        }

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

    @Override
    public List<StockRequest> getByRegion(Region region) {
        return repository.findByRegion(region);
    }

    @Override
    public List<StockRequest> getMyRequests(UUID userId) {
        return repository.findByPharmacistId(userId);
    }

    @Override
    public StockRequest approveRequest(Long requestId, Long deliveryAgentId) {

        StockRequest request = getById(requestId);

        request.setRequestStatus(RequestStatus.APPROVED);

        Delivery delivery = Delivery.builder()
                .deliveryAgentId(deliveryAgentId)
                .deliveryStatus(DeliveryStatus.PENDING)
                .deliveryDate(LocalDateTime.now())
                .trackingNumber("TRK-" + requestId)
                .request(request)
                .build();

        request.setDelivery(delivery);

        return repository.save(request);
    }

    @Override
    public StockRequest rejectRequest(Long requestId) {

        StockRequest request = getById(requestId);

        request.setRequestStatus(RequestStatus.REJECTED);

        return repository.save(request);
    }
}
