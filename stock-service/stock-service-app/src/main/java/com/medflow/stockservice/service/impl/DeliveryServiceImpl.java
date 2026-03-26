package com.medflow.stockservice.service.impl;

import com.medflow.stockservice.entity.Delivery;
import com.medflow.stockservice.repository.DeliveryRepository;
import com.medflow.stockservice.service.DeliveryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DeliveryServiceImpl implements DeliveryService {

    private final DeliveryRepository repository;

    @Override
    public Delivery create(Delivery delivery) {
        return repository.save(delivery);
    }

    @Override
    public List<Delivery> getAll() {
        return repository.findAll();
    }
}
