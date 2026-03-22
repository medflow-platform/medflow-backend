package com.medflow.hospitalservice.service.impl;

import com.medflow.hospitalservice.entity.Hospital;
import com.medflow.hospitalservice.exception.ResourceNotFoundException;
import com.medflow.hospitalservice.repository.HospitalRepository;
import com.medflow.hospitalservice.service.HospitalService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class HospitalServiceImpl implements HospitalService {

    private final HospitalRepository hospitalRepository;

    @Override
    public Hospital create(Hospital hospital) {
        return hospitalRepository.save(hospital);
    }

    @Override
    public List<Hospital> getAll() {
        return hospitalRepository.findAll();
    }

    @Override
    public Hospital getById(UUID id) {
        return hospitalRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hospital not found with id: " + id));
    }

    @Override
    public Hospital update(UUID id, Hospital hospital) {
        Hospital existing = getById(id);

        existing.setName(hospital.getName());
        existing.setAddress(hospital.getAddress());
        existing.setCity(hospital.getCity());
        existing.setCountry(hospital.getCountry());
        existing.setPhone(hospital.getPhone());
        existing.setEmail(hospital.getEmail());
        existing.setType(hospital.getType());
        existing.setStatus(hospital.getStatus());

        return hospitalRepository.save(existing);
    }

    @Override
    public void delete(UUID id) {
        hospitalRepository.deleteById(id);
    }
}