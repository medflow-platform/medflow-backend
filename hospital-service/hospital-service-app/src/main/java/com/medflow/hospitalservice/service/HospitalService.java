package com.medflow.hospitalservice.service;

import com.medflow.hospitalservice.entity.Hospital;

import java.util.List;
import java.util.UUID;

public interface HospitalService {

    Hospital create(Hospital hospital);

    List<Hospital> getAll();

    Hospital getById(UUID id);

    Hospital update(UUID id, Hospital hospital);

    void delete(UUID id);
}