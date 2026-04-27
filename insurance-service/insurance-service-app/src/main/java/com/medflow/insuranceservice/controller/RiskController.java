package com.medflow.insuranceservice.controller;

import com.medflow.insuranceservice.dto.RiskPredictionRequestDto;
import com.medflow.insuranceservice.dto.RiskPredictionResponseDto;
import com.medflow.insuranceservice.service.RiskScoringService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/insurance/risk")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class RiskController {

    private final RiskScoringService riskScoringService;

    @PostMapping("/predict")
    public ResponseEntity<RiskPredictionResponseDto> predictRisk(@RequestBody RiskPredictionRequestDto request) {
        return ResponseEntity.ok(riskScoringService.predictRisk(request));
    }
}
