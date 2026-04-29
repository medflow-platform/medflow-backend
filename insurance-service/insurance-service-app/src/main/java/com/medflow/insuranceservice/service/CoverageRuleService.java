package com.medflow.insuranceservice.service;

import com.medflow.insuranceservice.dto.CoverageRuleDto;

import java.util.List;

public interface CoverageRuleService {
    List<CoverageRuleDto> getRules(String companyCode);
    CoverageRuleDto saveRule(String companyCode, CoverageRuleDto dto);
    void deleteRule(Long id);
}
