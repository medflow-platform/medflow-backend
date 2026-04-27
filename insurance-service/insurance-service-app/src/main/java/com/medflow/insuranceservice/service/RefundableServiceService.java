package com.medflow.insuranceservice.service;

import com.medflow.insuranceservice.dto.RefundableServiceDto;

import java.util.List;

public interface RefundableServiceService {
    RefundableServiceDto create(RefundableServiceDto request);
    RefundableServiceDto update(Long id, RefundableServiceDto request);
    List<RefundableServiceDto> getAll();
    RefundableServiceDto getById(Long id);
    List<RefundableServiceDto> getByInsuranceCompanyId(Long insuranceCompanyId);
    List<RefundableServiceDto> getByInsuranceCompanyCode(String code);
    List<RefundableServiceDto> getActiveByInsuranceCompanyCode(String code);
    RefundableServiceDto updateActiveStatus(Long id, Boolean active);
    void delete(Long id);
}