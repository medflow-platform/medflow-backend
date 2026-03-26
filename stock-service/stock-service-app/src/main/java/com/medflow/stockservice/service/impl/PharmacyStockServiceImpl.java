package com.medflow.stockservice.service.impl;

import com.medflow.stockservice.entity.PharmacyStock;
import com.medflow.stockservice.repository.PharmacyStockRepository;
import com.medflow.stockservice.service.PharmacyStockService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PharmacyStockServiceImpl implements PharmacyStockService {

    private final PharmacyStockRepository repository;

    @Override
    public PharmacyStock create(PharmacyStock stock) {
        return repository.save(stock);
    }

    @Override
    public List<PharmacyStock> getAll() {
        return repository.findAll();
    }

    @Override
    public List<PharmacyStock> getLowStock() {
        return repository.findAll().stream()
                .filter(s -> s.getQuantity() <= s.getMinThreshold())
                .toList();
    }
}
