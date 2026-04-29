package com.medflow.insuranceservice.controller;

import com.medflow.insuranceservice.entity.PatientInsuranceRegistration;
import com.medflow.insuranceservice.entity.enums.RegistrationStatus;
import com.medflow.insuranceservice.repository.PatientInsuranceRegistrationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.Period;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/insurance/patients")
@RequiredArgsConstructor
@Slf4j
public class PatientHealthDataController {

    private final PatientInsuranceRegistrationRepository registrationRepository;

    @GetMapping("/health-data")
    public ResponseEntity<Map<String, Object>> getHealthData(@RequestParam String patientId) {
        List<PatientInsuranceRegistration> regs = registrationRepository.findByPatientId(patientId);
        
        PatientInsuranceRegistration reg = regs.stream()
                .filter(r -> r.getStatus() == RegistrationStatus.APPROVED)
                .findFirst()
                .orElse(null);
        
        if (reg == null) {
            return ResponseEntity.ok(Map.of(
                "age", 30,
                "bmi", 25.0,
                "smoker", false,
                "chronicConditions", ""
            ));
        }
        
        int age = reg.getAge() != null ? reg.getAge() : 30;
        double heightCm = 170;
        double weightKg = 70;
        
        if (reg.getBmi() != null && reg.getBmi() > 0) {
            double bmi = reg.getBmi();
            heightCm = Math.sqrt(bmi * 10000 / 25) * 10;
            weightKg = bmi * (heightCm / 100) * (heightCm / 100) / 100;
        }
        
        Map<String, Object> healthData = new HashMap<>();
        healthData.put("age", age);
        healthData.put("bmi", reg.getBmi() != null ? reg.getBmi() : 25.0);
        healthData.put("smoker", reg.getSmoker() != null ? reg.getSmoker() : false);
        healthData.put("chronicConditions", reg.getChronicConditions() != null ? reg.getChronicConditions() : "");
        
        return ResponseEntity.ok(healthData);
    }

    @PostMapping("/health-data")
    public ResponseEntity<Map<String, Object>> saveHealthData(@RequestBody Map<String, Object> payload) {
        String patientId = (String) payload.get("patientId");
        
        List<PatientInsuranceRegistration> regs = registrationRepository.findByPatientId(patientId);
        PatientInsuranceRegistration reg = regs.stream()
                .filter(r -> r.getStatus() == RegistrationStatus.APPROVED)
                .findFirst()
                .orElse(null);
        
        if (reg != null) {
            if (payload.containsKey("dateOfBirth")) {
                try {
                    String dob = payload.get("dateOfBirth").toString();
                    int age = Period.between(LocalDate.parse(dob), LocalDate.now()).getYears();
                    reg.setAge(age);
                } catch (Exception e) {}
            }
            if (payload.containsKey("height") && payload.containsKey("weight")) {
                double heightCm = ((Number) payload.get("height")).doubleValue();
                double weightKg = ((Number) payload.get("weight")).doubleValue();
                double heightM = heightCm / 100;
                double bmi = weightKg / (heightM * heightM);
                reg.setBmi(Math.round(bmi * 10.0) / 10.0);
            }
            if (payload.containsKey("smoker")) {
                reg.setSmoker((Boolean) payload.get("smoker"));
            }
            if (payload.containsKey("chronicConditions")) {
                reg.setChronicConditions((String) payload.get("chronicConditions"));
            }
            registrationRepository.save(reg);
        }
        
        return ResponseEntity.ok(Map.of("success", true));
    }
}