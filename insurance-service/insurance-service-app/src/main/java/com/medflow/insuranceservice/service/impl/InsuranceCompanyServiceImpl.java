package com.medflow.insuranceservice.service.impl;

import com.medflow.insuranceservice.dto.InsuranceCompanyDto;
import com.medflow.insuranceservice.entity.InsuranceCompany;
import com.medflow.insuranceservice.repository.InsuranceCompanyRepository;
import com.medflow.insuranceservice.service.InsuranceCompanyService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class InsuranceCompanyServiceImpl implements InsuranceCompanyService {

    private final InsuranceCompanyRepository insuranceCompanyRepository;

    @Override
    public InsuranceCompanyDto create(InsuranceCompanyDto request) {
        if (request.getCode() == null || request.getCode().trim().isEmpty()) {
            throw new IllegalArgumentException("Insurance company code is required");
        }

        if (request.getName() == null || request.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Insurance company name is required");
        }

        if (insuranceCompanyRepository.existsByCode(request.getCode().trim())) {
            throw new IllegalArgumentException("Insurance company code already exists: " + request.getCode());
        }

        InsuranceCompany insuranceCompany = InsuranceCompany.builder()
                .code(request.getCode().trim())
                .name(request.getName().trim())
                .description(request.getDescription())
                .contactEmail(request.getContactEmail())
                .contactPhone(request.getContactPhone())
                .website(request.getWebsite())
                .address(request.getAddress())
                .active(request.getActive() != null ? request.getActive() : true)
                .slaProcessingDays(request.getSlaProcessingDays())
                .defaultYearlyBudget(request.getDefaultYearlyBudget())
                .build();

        InsuranceCompany saved = insuranceCompanyRepository.save(insuranceCompany);
        return mapToDto(saved);
    }

    @Override
    public InsuranceCompanyDto update(Long id, InsuranceCompanyDto request) {
        InsuranceCompany existing = insuranceCompanyRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Insurance company not found with id: " + id));

        if (request.getCode() == null || request.getCode().trim().isEmpty()) {
            throw new IllegalArgumentException("Insurance company code is required");
        }

        if (request.getName() == null || request.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Insurance company name is required");
        }

        if (insuranceCompanyRepository.existsByCodeAndIdNot(request.getCode().trim(), id)) {
            throw new IllegalArgumentException("Insurance company code already exists: " + request.getCode());
        }

        existing.setCode(request.getCode().trim());
        existing.setName(request.getName().trim());
        existing.setDescription(request.getDescription());
        existing.setContactEmail(request.getContactEmail());
        existing.setContactPhone(request.getContactPhone());
        existing.setWebsite(request.getWebsite());
        existing.setAddress(request.getAddress());
        existing.setActive(request.getActive() != null ? request.getActive() : existing.getActive());
        existing.setSlaProcessingDays(request.getSlaProcessingDays());
        existing.setDefaultYearlyBudget(request.getDefaultYearlyBudget());

        InsuranceCompany updated = insuranceCompanyRepository.save(existing);
        return mapToDto(updated);
    }

    @Override
    public InsuranceCompanyDto getById(Long id) {
        InsuranceCompany insuranceCompany = insuranceCompanyRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Insurance company not found with id: " + id));

        return mapToDto(insuranceCompany);
    }

    @Override
    public List<InsuranceCompanyDto> getAll() {
        return insuranceCompanyRepository.findAll()
                .stream()
                .map(this::mapToDto)
                .toList();
    }

    @Override
    public InsuranceCompanyDto updateActiveStatus(Long id, Boolean active) {
        InsuranceCompany existing = insuranceCompanyRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Insurance company not found with id: " + id));

        existing.setActive(active != null ? active : existing.getActive());
        InsuranceCompany updated = insuranceCompanyRepository.save(existing);
        return mapToDto(updated);
    }

    @Override
    public void delete(Long id) {
        InsuranceCompany existing = insuranceCompanyRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Insurance company not found with id: " + id));

        insuranceCompanyRepository.delete(existing);
    }

    private InsuranceCompanyDto mapToDto(InsuranceCompany insuranceCompany) {
        return InsuranceCompanyDto.builder()
                .id(insuranceCompany.getId())
                .code(insuranceCompany.getCode())
                .name(insuranceCompany.getName())
                .description(insuranceCompany.getDescription())
                .contactEmail(insuranceCompany.getContactEmail())
                .contactPhone(insuranceCompany.getContactPhone())
                .website(insuranceCompany.getWebsite())
                .address(insuranceCompany.getAddress())
                .active(insuranceCompany.getActive())
                .slaProcessingDays(insuranceCompany.getSlaProcessingDays())
                .defaultYearlyBudget(insuranceCompany.getDefaultYearlyBudget())
                .build();
    }
    @Override
public InsuranceCompanyDto getByUserId(String userId) {
    InsuranceCompany company = insuranceCompanyRepository.findByUserId(userId)
            .orElseThrow(() -> new EntityNotFoundException("Insurance company not found for userId: " + userId));

    return mapToDto(company);
}
}