package com.medflow.stockservice.controller;

import com.medflow.stockservice.entity.StockRequest;
import com.medflow.stockservice.service.StockRequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/requests")
@RequiredArgsConstructor
public class StockRequestController {

    private final StockRequestService service;

    @PostMapping
    public StockRequest create(@RequestBody StockRequest request) {
        return service.create(request);
    }

    @GetMapping
    public List<StockRequest> getAll() {
        return service.getAll();
    }
}
