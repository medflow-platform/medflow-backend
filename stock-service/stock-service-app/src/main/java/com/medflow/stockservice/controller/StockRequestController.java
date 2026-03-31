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
}
