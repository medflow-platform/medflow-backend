package com.medflow.insuranceservice.controller;

import com.medflow.insuranceservice.dto.RefundableServiceDto;
import com.medflow.insuranceservice.service.RefundableServiceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/insurance/refund-services")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class RefundableServiceController {

    private final RefundableServiceService refundableServiceService;

    @PostMapping
    public ResponseEntity<RefundableServiceDto> create(@RequestBody RefundableServiceDto request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(refundableServiceService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<RefundableServiceDto> update(
            @PathVariable Long id,
            @RequestBody RefundableServiceDto request
    ) {
        return ResponseEntity.ok(refundableServiceService.update(id, request));
    }

    @GetMapping
    public ResponseEntity<List<RefundableServiceDto>> getAll() {
        return ResponseEntity.ok(refundableServiceService.getAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<RefundableServiceDto> getById(@PathVariable Long id) {
        return ResponseEntity.ok(refundableServiceService.getById(id));
    }

    @GetMapping("/company/{insuranceCompanyId}")
    public ResponseEntity<List<RefundableServiceDto>> getByInsuranceCompanyId(
            @PathVariable Long insuranceCompanyId
    ) {
        return ResponseEntity.ok(refundableServiceService.getByInsuranceCompanyId(insuranceCompanyId));
    }

    @GetMapping("/company/code/{code}")
    public ResponseEntity<List<RefundableServiceDto>> getByInsuranceCompanyCode(
            @PathVariable String code
    ) {
        return ResponseEntity.ok(refundableServiceService.getByInsuranceCompanyCode(code));
    }

    @GetMapping("/company/code/{code}/active")
    public ResponseEntity<List<RefundableServiceDto>> getActiveByInsuranceCompanyCode(
            @PathVariable String code
    ) {
        return ResponseEntity.ok(refundableServiceService.getActiveByInsuranceCompanyCode(code));
    }

    @PatchMapping("/{id}/active")
    public ResponseEntity<RefundableServiceDto> updateActiveStatus(
            @PathVariable Long id,
            @RequestBody Map<String, Boolean> body
    ) {
        Boolean active = body.get("active");
        return ResponseEntity.ok(refundableServiceService.updateActiveStatus(id, active));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        refundableServiceService.delete(id);
        return ResponseEntity.noContent().build();
    }
}