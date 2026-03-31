package com.medflow.stockservice.repository;

import com.medflow.stockservice.entity.StockRequest;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockRequestRepository extends JpaRepository<StockRequest, Long> {
}
