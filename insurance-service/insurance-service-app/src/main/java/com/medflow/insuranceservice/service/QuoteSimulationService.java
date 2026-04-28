package com.medflow.insuranceservice.service;

import com.medflow.insuranceservice.dto.QuoteSimulationDto;
import com.medflow.insuranceservice.dto.QuoteSimulationRequestDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class QuoteSimulationService {

    private static final double BASE_PREMIUM = 500.0;
    private static final double AGE_FACTOR = 10.0;
    private static final double BMI_FACTOR = 20.0;
    private static final double SMOKER_SURCHARGE = 200.0;
    private static final double CHRONIC_SURCHARGE = 300.0;
    private static final double PROFIT_MARGIN = 0.15;

    public QuoteSimulationDto calculateQuote(QuoteSimulationRequestDto request) {
        int age = request.getAge() != null ? request.getAge() : 30;
        double bmi = request.getBmi() != null ? request.getBmi() : 25.0;
        boolean smoker = request.getSmoker() != null ? request.getSmoker() : false;
        String chronic = request.getChronicConditions();
        
        double ageCost = age * AGE_FACTOR;
        double bmiCost = Math.max(0, (bmi - 25)) * BMI_FACTOR;
        double smokerCost = smoker ? SMOKER_SURCHARGE : 0;
        double chronicCost = (chronic != null && !chronic.isBlank()) ? CHRONIC_SURCHARGE : 0;
        
        double expectedClaimsCost = BASE_PREMIUM + ageCost + bmiCost + smokerCost + chronicCost;
        double profitMargin = expectedClaimsCost * PROFIT_MARGIN;
        
        String riskCategory = calculateRiskCategory(age, bmi, smoker, chronic);
        String details = String.format(
            "Base: %.0f + Age(%d)×%.0f: %.0f + BMI(%.1f>25)×%.0f: %.0f + Smoker: %.0f + Chronic: %.0f",
            BASE_PREMIUM, age, AGE_FACTOR, ageCost, bmi, BMI_FACTOR, bmiCost, smokerCost, chronicCost
        );
        
        return QuoteSimulationDto.builder()
                .patientId(request.getPatientId())
                .patientName(request.getPatientName())
                .age(age)
                .bmi(bmi)
                .smoker(smoker)
                .chronicConditions(chronic)
                .expectedClaimsCost(Math.round(expectedClaimsCost * 100.0) / 100.0)
                .profitMargin(Math.round(profitMargin * 100.0) / 100.0)
                .riskCategory(riskCategory)
                .calculationDetails(details)
                .build();
    }

    private String calculateRiskCategory(int age, double bmi, boolean smoker, String chronic) {
        int riskScore = 0;
        if (age > 50) riskScore += 2;
        else if (age > 35) riskScore += 1;
        if (bmi > 30) riskScore += 2;
        else if (bmi > 25) riskScore += 1;
        if (smoker) riskScore += 2;
        if (chronic != null && !chronic.isBlank()) riskScore += 3;
        
        if (riskScore >= 7) return "HIGH";
        if (riskScore >= 4) return "MEDIUM";
        return "LOW";
    }
}