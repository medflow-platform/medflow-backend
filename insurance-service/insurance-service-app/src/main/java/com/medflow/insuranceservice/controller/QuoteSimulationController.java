package com.medflow.insuranceservice.controller;

import com.medflow.insuranceservice.dto.QuoteSimulationDto;
import com.medflow.insuranceservice.dto.QuoteSimulationRequestDto;
import com.medflow.insuranceservice.entity.PatientInsuranceRegistration;
import com.medflow.insuranceservice.entity.enums.RegistrationStatus;
import com.medflow.insuranceservice.repository.PatientInsuranceRegistrationRepository;
import com.medflow.insuranceservice.service.QuoteSimulationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/insurance")
@RequiredArgsConstructor
@Slf4j
public class QuoteSimulationController {

    private final QuoteSimulationService quoteSimulationService;
    private final PatientInsuranceRegistrationRepository registrationRepository;

    @Value("${app.user-service.url:http://localhost:8081}")
    private String userServiceUrl;

    @GetMapping("/quote/patients")
    public ResponseEntity<List<QuoteSimulationDto>> getInsuredPatients() {
        RestTemplate restTemplate = new RestTemplate();
        List<QuoteSimulationDto> patients = registrationRepository
                .findAll().stream()
                .filter(r -> r.getStatus() == RegistrationStatus.APPROVED)
                .map(r -> {
                    int age = 30;
                    String dateOfBirth = null;
                    try {
                        String url = userServiceUrl + "/api/v1/users/" + r.getPatientId();
                        @SuppressWarnings("unchecked")
                        Map<String, Object> profile = restTemplate.getForObject(url, Map.class);
                        if (profile != null && profile.get("dateOfBirth") != null) {
                            dateOfBirth = profile.get("dateOfBirth").toString();
                            age = Period.between(LocalDate.parse(dateOfBirth), LocalDate.now()).getYears();
                        }
                    } catch (Exception e) {
                        log.warn("Could not fetch profile for patient {}: {}", r.getPatientId(), e.getMessage());
                    }
                    return QuoteSimulationDto.builder()
                            .patientId(r.getPatientId())
                            .patientName(r.getPatientName())
                            .age(age)
                            .bmi(r.getBmi() != null ? r.getBmi() : 0.0)
                            .smoker(r.getSmoker() != null ? r.getSmoker() : false)
                            .chronicConditions(r.getChronicConditions())
                            .build();
                })
                .toList();
        return ResponseEntity.ok(patients);
    }

    @PostMapping("/quote/simulate")
    public ResponseEntity<QuoteSimulationDto> simulateQuote(@RequestBody QuoteSimulationRequestDto request) {
        QuoteSimulationDto result = quoteSimulationService.calculateQuote(request);
        return ResponseEntity.ok(result);
    }
}