package com.medflow.hospitalservice.service.impl;

import com.medflow.hospitalservice.entity.Floor;
import com.medflow.hospitalservice.entity.Hospital;
import com.medflow.hospitalservice.exception.ResourceNotFoundException;
import com.medflow.hospitalservice.repository.FloorRepository;
import com.medflow.hospitalservice.service.FloorService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FloorServiceImpl implements FloorService {

    private final FloorRepository repository;

    @Override
    public Floor create(Floor floor) {
        return repository.save(floor);
    }

    @Override
    public List<Floor> getAll() {
        return repository.findAll();
    }

    @Override
    public List<Floor> getByHospital(Hospital hospital) {
        return repository.findByHospital(hospital);
    }

    @Override
    public Floor getById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Floor not found with id: " + id));
    }

    @Override
    public Floor update(UUID id, Floor floor) {
        Floor existing = getById(id);
        existing.setFloorNumber(floor.getFloorNumber());
        existing.setName(floor.getName());
        existing.setHospital(floor.getHospital());
        return repository.save(existing);
    }

    @Override
    public void delete(UUID id) {
        repository.deleteById(id);
    }
}