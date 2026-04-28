package com.medflow.insuranceservice.controller;

import com.medflow.insuranceservice.entity.InsuranceCompany;
import com.medflow.insuranceservice.entity.PatientInsuranceRegistration;
import com.medflow.insuranceservice.entity.enums.RegistrationStatus;
import com.medflow.insuranceservice.repository.InsuranceCompanyRepository;
import com.medflow.insuranceservice.repository.PatientInsuranceRegistrationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/insurance")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class PatientRegistrationController {

    private final PatientInsuranceRegistrationRepository registrationRepository;
    private final InsuranceCompanyRepository companyRepository;

    @PostMapping("/registrations")
    public ResponseEntity<?> createRegistration(@RequestBody Map<String, String> payload) {
        String patientId = payload.get("patientId");
        String patientName = payload.get("patientName");
        String companyCodeOrId = payload.get("insuranceCompany");
        String companyName = payload.getOrDefault("companyName", "Unknown Company");

        InsuranceCompany company = companyRepository.findByCode(companyCodeOrId)
                .orElseGet(() -> companyRepository.findByUserId(companyCodeOrId).orElse(null));

        if (company == null) {
            company = InsuranceCompany.builder()
                    .code(companyCodeOrId)
                    .userId(companyCodeOrId)
                    .name(companyName)
                    .active(true)
                    .build();
            company = companyRepository.save(company);
        }

        if (registrationRepository.existsByPatientIdAndInsuranceCompany_CodeAndStatus(patientId, company.getCode(), RegistrationStatus.PENDING) ||
            registrationRepository.existsByPatientIdAndInsuranceCompany_CodeAndStatus(patientId, company.getCode(), RegistrationStatus.APPROVED)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "Already registered or pending"));
        }

        PatientInsuranceRegistration reg = PatientInsuranceRegistration.builder()
                .patientId(patientId)
                .patientName(patientName)
                .insuranceCompany(company)
                .status(RegistrationStatus.PENDING)
                .build();

        PatientInsuranceRegistration saved = registrationRepository.save(reg);

        Map<String, Object> result = new HashMap<>();
        result.put("id", saved.getId());
        result.put("patientId", saved.getPatientId());
        result.put("patientName", saved.getPatientName());
        result.put("insuranceCompany", saved.getInsuranceCompany().getCode());
        result.put("insuranceCompanyName", saved.getInsuranceCompany().getName());
        result.put("status", saved.getStatus().name());
        result.put("createdAt", saved.getCreatedAt());
        return ResponseEntity.ok(result);
    }

    @GetMapping("/registrations/patient/{patientId}")
    public ResponseEntity<?> getPatientActiveRegistration(@PathVariable String patientId) {
        List<PatientInsuranceRegistration> regs = registrationRepository.findByPatientId(patientId);
        if (regs.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        PatientInsuranceRegistration active = regs.stream()
                .filter(r -> r.getStatus() == RegistrationStatus.APPROVED)
                .findFirst()
                .orElseGet(() -> regs.stream()
                        .filter(r -> r.getStatus() == RegistrationStatus.PENDING)
                        .findFirst()
                        .orElse(null));

        if (active == null) {
            return ResponseEntity.noContent().build();
        }
        Map<String, Object> result = new HashMap<>();
        result.put("id", active.getId());
        result.put("patientId", active.getPatientId());
        result.put("patientName", active.getPatientName());
        result.put("insuranceCompany", active.getInsuranceCompany().getCode());
        result.put("insuranceCompanyName", active.getInsuranceCompany().getName());
        result.put("status", active.getStatus().name());
        result.put("createdAt", active.getCreatedAt());
        return ResponseEntity.ok(result);
    }

    @GetMapping("/companies/{companyCode}/patients")
    public ResponseEntity<?> getCompanyPatients(@PathVariable String companyCode) {
        List<PatientInsuranceRegistration> patients = registrationRepository.findByInsuranceCompany_CodeAndStatus(companyCode, RegistrationStatus.APPROVED);
        return ResponseEntity.ok(patients.stream().map(active -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", active.getId());
            map.put("patientId", active.getPatientId());
            map.put("patientName", active.getPatientName());
            map.put("insuranceCompany", active.getInsuranceCompany().getCode());
            map.put("insuranceCompanyName", active.getInsuranceCompany().getName());
            map.put("status", active.getStatus().name());
            map.put("createdAt", active.getCreatedAt());
            return map;
        }).toList());
    }

    @GetMapping("/companies/{companyCode}/registrations/pending")
    public ResponseEntity<?> getCompanyPendingRegistrations(@PathVariable String companyCode) {
        List<PatientInsuranceRegistration> pending = registrationRepository.findByInsuranceCompany_CodeAndStatus(companyCode, RegistrationStatus.PENDING);
        
        if (pending.isEmpty()) {
            var companyOpt = companyRepository.findByUserId(companyCode);
            if (companyOpt.isPresent()) {
                pending = registrationRepository.findByInsuranceCompany_UserIdAndStatus(companyOpt.get().getUserId(), RegistrationStatus.PENDING);
            }
        }
        
        return ResponseEntity.ok(pending.stream().map(active -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", active.getId());
            map.put("patientId", active.getPatientId());
            map.put("patientName", active.getPatientName());
            map.put("insuranceCompany", active.getInsuranceCompany().getCode());
            map.put("insuranceCompanyName", active.getInsuranceCompany().getName());
            map.put("status", active.getStatus().name());
            map.put("monthlySalary", active.getMonthlySalary() != null ? active.getMonthlySalary() : 0);
            map.put("annualSalary", active.getAnnualSalary() != null ? active.getAnnualSalary() : 0);
            map.put("insurancePercentage", active.getInsurancePercentage() != null ? active.getInsurancePercentage() : 0);
map.put("annualCoverage", active.getAnnualCoverage() != null ? active.getAnnualCoverage() : 0);
            map.put("age", active.getAge() != null ? active.getAge() : 0);
            map.put("bmi", active.getBmi() != null ? active.getBmi() : 0);
            map.put("smoker", active.getSmoker() != null ? active.getSmoker() : false);
            map.put("chronicConditions", active.getChronicConditions() != null ? active.getChronicConditions() : "");
            map.put("createdAt", active.getCreatedAt());
            return map;
        }).toList());
    }

    @GetMapping("/registrations/approved")
    public ResponseEntity<?> getAllApprovedRegistrations() {
        List<PatientInsuranceRegistration> approved = registrationRepository.findByStatus(RegistrationStatus.APPROVED);
        return ResponseEntity.ok(approved.stream().map(r -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", r.getId());
            map.put("patientId", r.getPatientId());
            map.put("patientName", r.getPatientName());
            map.put("insuranceCompany", r.getInsuranceCompany().getCode());
            map.put("insuranceCompanyName", r.getInsuranceCompany().getName());
            map.put("status", r.getStatus().name());
            map.put("monthlySalary", r.getMonthlySalary() != null ? r.getMonthlySalary() : 0);
            map.put("annualSalary", r.getAnnualSalary() != null ? r.getAnnualSalary() : 0);
            map.put("insurancePercentage", r.getInsurancePercentage() != null ? r.getInsurancePercentage() : 0);
            map.put("annualCoverage", r.getAnnualCoverage() != null ? r.getAnnualCoverage() : 0);
            map.put("createdAt", r.getCreatedAt());
            return map;
        }).toList());
    }

    @GetMapping("/registrations/pending")
    public ResponseEntity<?> getAllPendingRegistrations() {
        List<PatientInsuranceRegistration> pending = registrationRepository.findByStatus(RegistrationStatus.PENDING);
        return ResponseEntity.ok(pending.stream().map(active -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", active.getId());
            map.put("patientId", active.getPatientId());
            map.put("patientName", active.getPatientName());
            map.put("insuranceCompany", active.getInsuranceCompany().getCode());
            map.put("insuranceCompanyName", active.getInsuranceCompany().getName());
            map.put("status", active.getStatus().name());
            map.put("monthlySalary", active.getMonthlySalary() != null ? active.getMonthlySalary() : 0);
            map.put("annualSalary", active.getAnnualSalary() != null ? active.getAnnualSalary() : 0);
            map.put("insurancePercentage", active.getInsurancePercentage() != null ? active.getInsurancePercentage() : 0);
            map.put("annualCoverage", active.getAnnualCoverage() != null ? active.getAnnualCoverage() : 0);
            map.put("createdAt", active.getCreatedAt());
            return map;
        }).toList());
    }

    @GetMapping("/registrations/all")
    public ResponseEntity<?> getAllRegistrations() {
        List<PatientInsuranceRegistration> all = registrationRepository.findAll();
        return ResponseEntity.ok(all.stream().map(r -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", r.getId());
            map.put("patientId", r.getPatientId());
            map.put("patientName", r.getPatientName());
            map.put("insuranceCompany", r.getInsuranceCompany().getCode());
            map.put("insuranceCompanyName", r.getInsuranceCompany().getName());
            map.put("status", r.getStatus().name());
            map.put("monthlySalary", r.getMonthlySalary() != null ? r.getMonthlySalary() : 0);
            map.put("annualSalary", r.getAnnualSalary() != null ? r.getAnnualSalary() : 0);
            map.put("insurancePercentage", r.getInsurancePercentage() != null ? r.getInsurancePercentage() : 0);
            map.put("annualCoverage", r.getAnnualCoverage() != null ? r.getAnnualCoverage() : 0);
            map.put("createdAt", r.getCreatedAt());
            return map;
        }).toList());
    }

    @DeleteMapping("/companies/{companyCode}/patients/{patientId}/terminate")
    public ResponseEntity<?> terminatePatientCoverage(
            @PathVariable String companyCode,
            @PathVariable String patientId) {

        List<PatientInsuranceRegistration> regs = registrationRepository
                .findByInsuranceCompany_CodeAndStatus(companyCode, RegistrationStatus.APPROVED);

        PatientInsuranceRegistration reg = regs.stream()
                .filter(r -> r.getPatientId().equals(patientId))
                .findFirst()
                .orElse(null);

        if (reg == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "No active registration found for this patient in company " + companyCode));
        }

        reg.setStatus(RegistrationStatus.TERMINATED);
        registrationRepository.save(reg);

        return ResponseEntity.ok(Map.of(
                "message", "Patient coverage successfully terminated",
                "patientId", patientId,
                "companyCode", companyCode
        ));
    }

    @PatchMapping("/registrations/{id}/status")
    public ResponseEntity<?> updateRegistrationStatus(@PathVariable Long id, @RequestBody Map<String, Object> payload) {
        PatientInsuranceRegistration reg = registrationRepository.findById(id)
                .orElse(null);

        if (reg == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Registration not found"));
        }

        String statusStr = (String) payload.get("status");
        if (statusStr != null) {
            reg.setStatus(RegistrationStatus.valueOf(statusStr));
        }

        if (payload.containsKey("monthlySalary")) {
            reg.setMonthlySalary(((Number) payload.get("monthlySalary")).doubleValue());
        }
        if (payload.containsKey("annualSalary")) {
            reg.setAnnualSalary(((Number) payload.get("annualSalary")).doubleValue());
        }
        if (payload.containsKey("insurancePercentage")) {
            reg.setInsurancePercentage(((Number) payload.get("insurancePercentage")).doubleValue());
        }
        if (payload.containsKey("annualCoverage")) {
            reg.setAnnualCoverage(((Number) payload.get("annualCoverage")).doubleValue());
        }

        registrationRepository.save(reg);

        Map<String, Object> result = new HashMap<>();
        result.put("id", reg.getId());
        result.put("patientId", reg.getPatientId());
        result.put("patientName", reg.getPatientName());
        result.put("insuranceCompany", reg.getInsuranceCompany().getCode());
        result.put("insuranceCompanyName", reg.getInsuranceCompany().getName());
        result.put("status", reg.getStatus().name());
        result.put("monthlySalary", reg.getMonthlySalary() != null ? reg.getMonthlySalary() : 0);
        result.put("annualSalary", reg.getAnnualSalary() != null ? reg.getAnnualSalary() : 0);
        result.put("insurancePercentage", reg.getInsurancePercentage() != null ? reg.getInsurancePercentage() : 0);
        result.put("annualCoverage", reg.getAnnualCoverage() != null ? reg.getAnnualCoverage() : 0);
        result.put("createdAt", reg.getCreatedAt());
        return ResponseEntity.ok(result);
    }

    @PostMapping("/seed-demo-data")
    public ResponseEntity<?> seedDemoData() {
        InsuranceCompany company = companyRepository.findByCode("STAR")
                .orElseGet(() -> InsuranceCompany.builder()
                        .code("STAR")
                        .userId("STAR")
                        .name("STAR Assurances")
                        .active(true)
                        .build());
        company = companyRepository.save(company);

        String[][] demoPatients = {
            {"P001", "Mohamed Ben Ali"},
            {"P002", "Fatma Trabelsi"},
            {"P003", "Ali Khemiri"}
        };

        int created = 0;
        for (String[] patient : demoPatients) {
            boolean exists = registrationRepository.existsByPatientIdAndInsuranceCompany_CodeAndStatus(
                    patient[0], company.getCode(), RegistrationStatus.PENDING);
            if (!exists) {
                PatientInsuranceRegistration reg = PatientInsuranceRegistration.builder()
                        .patientId(patient[0])
                        .patientName(patient[1])
                        .insuranceCompany(company)
                        .status(RegistrationStatus.PENDING)
                        .build();
                registrationRepository.save(reg);
                created++;
            }
        }

        return ResponseEntity.ok(Map.of(
                "message", "Demo data created",
                "company", company.getCode(),
                "registrationsCreated", created
        ));
    }
}