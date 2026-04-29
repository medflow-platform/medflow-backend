package com.medflow.insuranceservice.service.impl;

import com.medflow.insuranceservice.dto.CoverageRuleDto;
import com.medflow.insuranceservice.entity.CoverageRule;
import com.medflow.insuranceservice.entity.InsuranceCompany;
import com.medflow.insuranceservice.repository.CoverageRuleRepository;
import com.medflow.insuranceservice.repository.InsuranceCompanyRepository;
import com.medflow.insuranceservice.service.CoverageRuleService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class CoverageRuleServiceImpl implements CoverageRuleService {

    private final CoverageRuleRepository coverageRuleRepository;
    private final InsuranceCompanyRepository insuranceCompanyRepository;

    @Override
    public List<CoverageRuleDto> getRules(String companyCode) {
        return coverageRuleRepository.findByInsuranceCompany_Code(companyCode)
                .stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Override
    public CoverageRuleDto saveRule(String companyCode, CoverageRuleDto dto) {
        InsuranceCompany company = insuranceCompanyRepository.findByCode(companyCode)
                .orElseThrow(() -> new RuntimeException("Insurance company not found: " + companyCode));

        // Upsert: update if rule already exists for this careType, create otherwise
        CoverageRule rule = coverageRuleRepository
                .findByInsuranceCompany_CodeAndCareType(companyCode, dto.getCareType())
                .orElse(CoverageRule.builder()
                        .insuranceCompany(company)
                        .careType(dto.getCareType())
                        .build());

        rule.setCoveragePercentage(dto.getCoveragePercentage());
        rule.setMaxCoverageAmount(dto.getMaxCoverageAmount());

        return toDto(coverageRuleRepository.save(rule));
    }

    @Override
    public void deleteRule(Long id) {
        coverageRuleRepository.deleteById(id);
    }

    private CoverageRuleDto toDto(CoverageRule rule) {
        return CoverageRuleDto.builder()
                .id(rule.getId())
                .insuranceCompanyCode(rule.getInsuranceCompany().getCode())
                .careType(rule.getCareType())
                .coveragePercentage(rule.getCoveragePercentage())
                .maxCoverageAmount(rule.getMaxCoverageAmount())
                .build();
    }
}
