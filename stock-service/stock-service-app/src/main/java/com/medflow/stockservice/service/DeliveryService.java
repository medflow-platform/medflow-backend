package com.medflow.stockservice.service;

import com.medflow.stockservice.entity.Delivery;
import java.util.List;

public interface DeliveryService {
    Delivery create(Delivery delivery);
    List<Delivery> getAll();
}
