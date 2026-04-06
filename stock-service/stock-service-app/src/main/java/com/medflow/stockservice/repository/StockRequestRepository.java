package com.medflow.stockservice.repository;

import com.medflow.stockservice.entity.StockRequest;
import com.medflow.stockservice.entity.enums.Region;
import com.medflow.stockservice.entity.enums.RequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StockRequestRepository extends JpaRepository<StockRequest, Long> {

    List<StockRequest> findByRegion(Region region);

    List<StockRequest> findByPharmacistId(UUID pharmacistId);

    List<StockRequest> findByRegionAndRequestStatus(Region region, RequestStatus status);
}
