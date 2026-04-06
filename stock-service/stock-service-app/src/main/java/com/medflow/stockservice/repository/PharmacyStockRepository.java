package com.medflow.stockservice.repository;

import com.medflow.stockservice.entity.PharmacyStock;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PharmacyStockRepository extends JpaRepository<PharmacyStock, Long> {
}
