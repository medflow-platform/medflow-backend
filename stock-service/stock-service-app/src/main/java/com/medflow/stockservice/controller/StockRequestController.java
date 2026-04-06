package com.medflow.stockservice.controller;

import com.medflow.stockservice.entity.StockRequest;
import com.medflow.stockservice.entity.enums.Region;
import com.medflow.stockservice.service.StockRequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/requests")
@RequiredArgsConstructor
public class StockRequestController {

    private final StockRequestService service;

    @PostMapping
    public StockRequest create(
            @RequestBody StockRequest request,
            @RequestHeader("userId") UUID userId // ✅ IMPORTANT
    ) {
        return service.create(request, userId);
    }

    @GetMapping
    public List<StockRequest> getAll() {
        return service.getAll();
    }

    @GetMapping("/{id}")
    public StockRequest getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PutMapping("/{id}")
    public StockRequest update(@PathVariable Long id, @RequestBody StockRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @GetMapping("/region/{region}")
    public List<StockRequest> getByRegion(@PathVariable Region region) {
        return service.getByRegion(region);
    }

    @PutMapping("/{id}/approve")
    public StockRequest approve(
            @PathVariable Long id,
            @RequestParam Long deliveryAgentId
    ) {
        return service.approveRequest(id, deliveryAgentId);
    }

    @PutMapping("/{id}/reject")
    public StockRequest reject(@PathVariable Long id) {
        return service.rejectRequest(id);
    }
}
