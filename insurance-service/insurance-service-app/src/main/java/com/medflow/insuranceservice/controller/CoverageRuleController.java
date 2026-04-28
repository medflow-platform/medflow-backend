package com.medflow.insuranceservice.controller;

import com.medflow.insuranceservice.dto.CoverageRuleDto;
import com.medflow.insuranceservice.entity.InsuranceCompany;
import com.medflow.insuranceservice.entity.enums.CareType;
import com.medflow.insuranceservice.repository.InsuranceCompanyRepository;
import com.medflow.insuranceservice.service.CoverageRuleService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/insurance/companies/{companyCode}/coverage-rules")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class CoverageRuleController {

    private final CoverageRuleService coverageRuleService;
    private final InsuranceCompanyRepository companyRepository;

    /**
     * GET /api/v1/insurance/companies/{companyCode}/coverage-rules
     * Returns all coverage rules for the given company.
     * If none exist yet, seeds defaults (80% coverage across all care types).
     */
    @GetMapping
    public ResponseEntity<List<CoverageRuleDto>> getRules(@PathVariable String companyCode) {
        List<CoverageRuleDto> rules = coverageRuleService.getRules(companyCode);

        // If no rules exist yet, seed default rules for this company
        if (rules.isEmpty()) {
            Optional<InsuranceCompany> companyOpt = companyRepository.findByCode(companyCode);
            if (companyOpt.isPresent()) {
                rules = seedDefaultRules(companyCode);
            }
        }

        return ResponseEntity.ok(rules);
    }

    /**
     * POST /api/v1/insurance/companies/{companyCode}/coverage-rules
     * Create or update a coverage rule for a specific care type.
     */
    @PostMapping
    public ResponseEntity<CoverageRuleDto> saveRule(
            @PathVariable String companyCode,
            @RequestBody CoverageRuleDto dto) {

        // Ensure the company exists before saving
        companyRepository.findByCode(companyCode)
                .orElseThrow(() -> new IllegalArgumentException("Company not found: " + companyCode));

        CoverageRuleDto saved = coverageRuleService.saveRule(companyCode, dto);
        return ResponseEntity.ok(saved);
    }

    /**
     * DELETE /api/v1/insurance/companies/coverage-rules/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRule(@PathVariable Long id) {
        coverageRuleService.deleteRule(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Seeds a default 80% coverage rule for all CareTypes for a new company.
     */
    private List<CoverageRuleDto> seedDefaultRules(String companyCode) {
        return Arrays.stream(CareType.values()).map(careType -> {
            CoverageRuleDto dto = CoverageRuleDto.builder()
                    .careType(careType)
                    .coveragePercentage(new BigDecimal("80.00"))
                    .maxCoverageAmount(null)
                    .build();
            return coverageRuleService.saveRule(companyCode, dto);
        }).collect(Collectors.toList());
    }
}
