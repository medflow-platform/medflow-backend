package com.medflow.stockservice.controller;

import com.medflow.stockservice.entity.RequestItem;
import com.medflow.stockservice.service.RequestItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/request-items")
@RequiredArgsConstructor
public class RequestItemController {

    private final RequestItemService service;

    @PostMapping
    public RequestItem create(@RequestBody RequestItem item) {
        return service.create(item);
    }

    @GetMapping
    public List<RequestItem> getAll() {
        return service.getAll();
    }
}
