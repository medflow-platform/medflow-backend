package com.medflow.stockservice.service.impl;

import com.medflow.stockservice.entity.RequestItem;
import com.medflow.stockservice.repository.RequestItemRepository;
import com.medflow.stockservice.service.RequestItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RequestItemServiceImpl implements RequestItemService {

    private final RequestItemRepository repository;

    @Override
    public RequestItem create(RequestItem item) {
        return repository.save(item);
    }

    @Override
    public List<RequestItem> getAll() {
        return repository.findAll();
    }
}
