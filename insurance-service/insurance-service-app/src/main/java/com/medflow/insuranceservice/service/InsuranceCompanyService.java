package com.medflow.insuranceservice.service;

import com.medflow.insuranceservice.dto.InsuranceCompanyDto;

import java.util.List;

public interface InsuranceCompanyService {

    InsuranceCompanyDto create(InsuranceCompanyDto request);

    InsuranceCompanyDto update(Long id, InsuranceCompanyDto request);

    InsuranceCompanyDto getById(Long id);

    List<InsuranceCompanyDto> getAll();

    InsuranceCompanyDto updateActiveStatus(Long id, Boolean active);
    InsuranceCompanyDto getByUserId(String userId);

    void delete(Long id);
}