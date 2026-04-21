package com.medflow.insuranceservice.service;

import com.medflow.insuranceservice.dto.RiskPredictionRequestDto;
import com.medflow.insuranceservice.dto.RiskPredictionResponseDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
public class RiskScoringService {

    private final RestTemplate restTemplate;
    
    // Configurable via application.properties, default to localhost:5000 if not set
    @Value("${ai.risk-scoring.url:http://localhost:5000/predict}")
    private String riskScoringUrl;

    public RiskScoringService() {
        this.restTemplate = new RestTemplate();
    }

    public RiskPredictionResponseDto predictRisk(RiskPredictionRequestDto requestDto) {
        log.info("Calling AI Risk Scoring Service for patient risk evaluation");
        
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            
            // Map the request DTO to the JSON structure expected by the Flask API
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("age", requestDto.getAge());
            requestBody.put("bmi", requestDto.getBmi());
            requestBody.put("smoker", Boolean.TRUE.equals(requestDto.getSmoker()) ? 1 : 0);
            requestBody.put("medicalHistoryScore", requestDto.getMedicalHistoryScore());
            requestBody.put("preExistingConditions", requestDto.getPreExistingConditions());

            HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(requestBody, headers);

            // Make the HTTP POST call to the Python microservice
            return restTemplate.postForObject(riskScoringUrl, requestEntity, RiskPredictionResponseDto.class);
            
        } catch (Exception e) {
            log.error("Failed to call AI Risk Scoring Service at {}: {}", riskScoringUrl, e.getMessage());
            throw new RuntimeException("Could not calculate risk score. Ensure the AI microservice is running. Error: " + e.getMessage());
        }
    }
}
