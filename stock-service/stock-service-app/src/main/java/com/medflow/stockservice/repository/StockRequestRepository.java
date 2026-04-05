package com.medflow.stockservice.repository;

import com.medflow.stockservice.entity.StockRequest;
import com.medflow.stockservice.entity.enums.Region;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockRequestRepository extends JpaRepository<StockRequest, Long> {
    List<StockRequest> findByRegion(Region region);
}
