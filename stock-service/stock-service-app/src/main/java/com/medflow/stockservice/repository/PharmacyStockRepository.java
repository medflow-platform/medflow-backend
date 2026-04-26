package com.medflow.stockservice.repository;

import com.medflow.stockservice.entity.PharmacyStock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface PharmacyStockRepository extends JpaRepository<PharmacyStock, Long> {

    @Query("SELECT p.product.productName, p.availableQuantity FROM PharmacyStock p")
    List<Object[]> getStockStats();
}
