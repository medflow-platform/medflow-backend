package com.medflow.stockservice.controller;

import com.medflow.stockservice.entity.Delivery;
import com.medflow.stockservice.service.DeliveryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@RestController
@RequestMapping("/api/deliveries")
@RequiredArgsConstructor
public class DeliveryController {

    private final DeliveryService service;


    @PostMapping
    public Delivery create(@RequestBody Delivery delivery) {
        return service.create(delivery);
    }

    @GetMapping
    public List<Delivery> getAll() {
        return service.getAll();
    }

    @GetMapping("/{id}")
    public Delivery getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PutMapping("/{id}")
    public Delivery update(@PathVariable Long id, @RequestBody Delivery delivery) {
        return service.update(id, delivery);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @GetMapping("/agents")
    public List<Object> getAgents() {

        RestTemplate restTemplate = new RestTemplate();

        String url = "http://localhost:8081/api/delivery-agents";

        List<?> agents = restTemplate.getForObject(url, List.class);

        return (List<Object>) agents;
    }
}
