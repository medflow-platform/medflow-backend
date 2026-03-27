package com.medflow.stockservice.service.impl;

import com.medflow.stockservice.entity.PharmacyProduct;
import com.medflow.stockservice.entity.RequestItem;
import com.medflow.stockservice.entity.StockRequest;
import com.medflow.stockservice.repository.PharmacyProductRepository;
import com.medflow.stockservice.repository.RequestItemRepository;
import com.medflow.stockservice.repository.StockRequestRepository;
import com.medflow.stockservice.service.RequestItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RequestItemServiceImpl implements RequestItemService {

    private final RequestItemRepository repository;
    private final PharmacyProductRepository productRepository;
    private final StockRequestRepository requestRepository;

    @Override
    public RequestItem create(RequestItem item) {

        // 🔥 récupérer produit réel depuis DB
        PharmacyProduct product = productRepository.findById(
                item.getProduct().getId()
        ).orElseThrow(() -> new RuntimeException("Product not found"));

        // 🔥 récupérer request réelle depuis DB
        StockRequest request = requestRepository.findById(
                item.getRequest().getId()
        ).orElseThrow(() -> new RuntimeException("Request not found"));

        // 🔥 SET les vraies entités
        item.setProduct(product);
        item.setRequest(request);

        return repository.save(item);
    }


    @Override
    public List<RequestItem> getAll() {
        return repository.findAll();
    }

    @Override
    public RequestItem getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Item not found"));
    }

    @Override
    public RequestItem update(Long id, RequestItem item) {
        RequestItem existing = getById(id);

        if (item.getRequestedQuantity() != null) {
            existing.setRequestedQuantity(item.getRequestedQuantity());
        }

        if (item.getItemNote() != null) {
            existing.setItemNote(item.getItemNote());
        }

        if (item.getProduct() != null) {
            existing.setProduct(item.getProduct());
        }

        return repository.save(existing);
    }

    @Override
    public void delete(Long id) {
        repository.deleteById(id);
    }
}
