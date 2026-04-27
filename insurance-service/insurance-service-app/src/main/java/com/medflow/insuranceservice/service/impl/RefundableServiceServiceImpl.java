package com.medflow.insuranceservice.service.impl;

import com.medflow.insuranceservice.dto.RefundableServiceDto;
import com.medflow.insuranceservice.entity.InsuranceCompany;
import com.medflow.insuranceservice.entity.RefundableService;
import com.medflow.insuranceservice.repository.InsuranceCompanyRepository;
import com.medflow.insuranceservice.repository.RefundableServiceRepository;
import com.medflow.insuranceservice.service.RefundableServiceService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RefundableServiceServiceImpl implements RefundableServiceService {

    private final RefundableServiceRepository refundableServiceRepository;
    private final InsuranceCompanyRepository insuranceCompanyRepository;

    @Override
    public RefundableServiceDto create(RefundableServiceDto request) {
        InsuranceCompany insuranceCompany = insuranceCompanyRepository.findById(request.getInsuranceCompanyId())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Insurance company not found with id: " + request.getInsuranceCompanyId()
                ));

        RefundableService entity = RefundableService.builder()
                .insuranceCompany(insuranceCompany)
                .serviceCode(request.getServiceCode())
                .serviceName(request.getServiceName())
                .careType(request.getCareType())
                .refundStrategy(request.getRefundStrategy())
                .refundValue(request.getRefundValue())
                .maxRefundAmount(request.getMaxRefundAmount())
                .requiresDocument(Boolean.TRUE.equals(request.getRequiresDocument()))
                .requiresHospitalValidation(Boolean.TRUE.equals(request.getRequiresHospitalValidation()))
                .active(request.getActive() == null ? true : request.getActive())
                .notes(request.getNotes())
                .build();

        return mapToDto(refundableServiceRepository.save(entity));
    }

    @Override
    public RefundableServiceDto update(Long id, RefundableServiceDto request) {
        RefundableService existing = refundableServiceRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Refundable service not found with id: " + id));

        InsuranceCompany insuranceCompany = insuranceCompanyRepository.findById(request.getInsuranceCompanyId())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Insurance company not found with id: " + request.getInsuranceCompanyId()
                ));

        existing.setInsuranceCompany(insuranceCompany);
        existing.setServiceCode(request.getServiceCode());
        existing.setServiceName(request.getServiceName());
        existing.setCareType(request.getCareType());
        existing.setRefundStrategy(request.getRefundStrategy());
        existing.setRefundValue(request.getRefundValue());
        existing.setMaxRefundAmount(request.getMaxRefundAmount());
        existing.setRequiresDocument(Boolean.TRUE.equals(request.getRequiresDocument()));
        existing.setRequiresHospitalValidation(Boolean.TRUE.equals(request.getRequiresHospitalValidation()));
        existing.setActive(request.getActive() == null ? existing.getActive() : request.getActive());
        existing.setNotes(request.getNotes());

        return mapToDto(refundableServiceRepository.save(existing));
    }

    @Override
    public List<RefundableServiceDto> getAll() {
        return refundableServiceRepository.findAll()
                .stream()
                .map(this::mapToDto)
                .toList();
    }

    @Override
    public RefundableServiceDto getById(Long id) {
        RefundableService entity = refundableServiceRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Refundable service not found with id: " + id));
        return mapToDto(entity);
    }

    @Override
    public List<RefundableServiceDto> getByInsuranceCompanyId(Long insuranceCompanyId) {
        return refundableServiceRepository.findByInsuranceCompany_Id(insuranceCompanyId)
                .stream()
                .map(this::mapToDto)
                .toList();
    }

    @Override
    public List<RefundableServiceDto> getByInsuranceCompanyCode(String code) {
        return refundableServiceRepository.findByInsuranceCompany_Code(code)
                .stream()
                .map(this::mapToDto)
                .toList();
    }

    @Override
    public List<RefundableServiceDto> getActiveByInsuranceCompanyCode(String code) {
        return refundableServiceRepository.findByInsuranceCompany_CodeAndActiveTrue(code)
                .stream()
                .map(this::mapToDto)
                .toList();
    }

    @Override
    public RefundableServiceDto updateActiveStatus(Long id, Boolean active) {
        RefundableService entity = refundableServiceRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Refundable service not found with id: " + id));

        entity.setActive(active);
        return mapToDto(refundableServiceRepository.save(entity));
    }

    @Override
    public void delete(Long id) {
        if (!refundableServiceRepository.existsById(id)) {
            throw new EntityNotFoundException("Refundable service not found with id: " + id);
        }
        refundableServiceRepository.deleteById(id);
    }

    private RefundableServiceDto mapToDto(RefundableService entity) {
        return RefundableServiceDto.builder()
                .id(entity.getId())
                .insuranceCompanyId(entity.getInsuranceCompany() != null ? entity.getInsuranceCompany().getId() : null)
                .insuranceCompanyCode(entity.getInsuranceCompany() != null ? entity.getInsuranceCompany().getCode() : null)
                .insuranceCompanyName(entity.getInsuranceCompany() != null ? entity.getInsuranceCompany().getName() : null)
                .serviceCode(entity.getServiceCode())
                .serviceName(entity.getServiceName())
                .careType(entity.getCareType())
                .refundStrategy(entity.getRefundStrategy())
                .refundValue(entity.getRefundValue())
                .maxRefundAmount(entity.getMaxRefundAmount())
                .requiresDocument(entity.getRequiresDocument())
                .requiresHospitalValidation(entity.getRequiresHospitalValidation())
                .active(entity.getActive())
                .notes(entity.getNotes())
                .build();
    }
}