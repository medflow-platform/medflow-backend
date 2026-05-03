package com.medflow.insuranceservice.controller;

import com.medflow.insuranceservice.dto.*;
import com.medflow.insuranceservice.entity.Claim;
import com.medflow.insuranceservice.entity.enums.ClaimStatus;
import com.medflow.insuranceservice.mapper.ClaimMapper;
import com.medflow.insuranceservice.repository.BankAccountRepository;
import com.medflow.insuranceservice.service.*;
import io.micrometer.core.instrument.Timer;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/insurance")
@RequiredArgsConstructor
@Slf4j
public class InsuranceController {

    private final ClaimService claimService;
    private final FraudDetectionEngine fraudDetectionEngine;
    private final OcrService ocrService;
    private final PaymentService paymentService;
    private final FileStorageService fileStorageService;
    private final BankAccountRepository bankAccountRepository;
    private final ClaimMapper claimMapper;
    private final MetricsService metricsService;

    @PostMapping("/claims")
    public ResponseEntity<ApiResponse<ClaimResponseDto>> createClaim(@Valid @RequestBody CreateClaimRequestDto dto) {
        Timer.Sample sample = metricsService.startTimer();
        try {
            Claim claim = claimMapper.toEntity(dto);
            Claim saved = claimService.createClaim(claim);

            String fraudReason = fraudDetectionEngine.analyzeClaimForFraud(saved);
            if (fraudReason != null) {
                saved.setAiFraudReason(fraudReason);
                saved.setAiRiskScore(0.95);
                saved.setStatus(ClaimStatus.FLAGGED);
                saved = claimService.save(saved);
                metricsService.recordFraudDetected();
                metricsService.recordClaimFlagged();
            }

            metricsService.recordClaimCreated();
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponse.ok(claimMapper.toResponseDto(saved), "Claim created successfully."));
        } finally {
            metricsService.recordProcessingTime(sample, "createClaim");
        }
    }

    @GetMapping("/claims")
    public ResponseEntity<ApiResponse<Page<ClaimResponseDto>>> getAllClaims(Pageable pageable) {
        Page<Claim> claims = claimService.getAllClaims(pageable);
        Page<ClaimResponseDto> dtos = claims.map(claimMapper::toResponseDto);
        return ResponseEntity.ok(ApiResponse.ok(dtos));
    }

    @GetMapping("/claims/{id}")
    public ResponseEntity<ApiResponse<ClaimResponseDto>> getClaimById(@PathVariable Long id) {
        Claim claim = claimService.getClaimById(id);
        return ResponseEntity.ok(ApiResponse.ok(claimMapper.toResponseDto(claim)));
    }

    @GetMapping("/claims/patient/{patientId}")
    public ResponseEntity<ApiResponse<List<ClaimResponseDto>>> getByPatient(@PathVariable String patientId) {
        List<ClaimResponseDto> dtos = claimService.getClaimsByPatient(patientId).stream()
                .map(claimMapper::toResponseDto)
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(dtos));
    }

    @GetMapping("/claims/doctor/{doctorId}")
    public ResponseEntity<ApiResponse<List<ClaimResponseDto>>> getByDoctor(@PathVariable String doctorId) {
        List<ClaimResponseDto> dtos = claimService.getClaimsByDoctor(doctorId).stream()
                .map(claimMapper::toResponseDto)
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(dtos));
    }

    @GetMapping("/claims/status/{status}")
    public ResponseEntity<ApiResponse<List<ClaimResponseDto>>> getByStatus(@PathVariable ClaimStatus status) {
        List<ClaimResponseDto> dtos = claimService.getClaimsByStatus(status).stream()
                .map(claimMapper::toResponseDto)
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(dtos));
    }

    @GetMapping("/claims/company/{company}")
    public ResponseEntity<ApiResponse<List<ClaimResponseDto>>> getByCompany(@PathVariable String company) {
        List<ClaimResponseDto> dtos = claimService.getClaimsByInsuranceCompany(company).stream()
                .map(claimMapper::toResponseDto)
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(dtos));
    }

    @PutMapping("/claims/{id}")
    public ResponseEntity<ApiResponse<ClaimResponseDto>> updateClaim(
            @PathVariable Long id,
            @Valid @RequestBody CreateClaimRequestDto dto) {
        Claim existing = claimService.getClaimById(id);
        existing.setPatientName(dto.getPatientName());
        existing.setPatientEmail(dto.getPatientEmail());
        existing.setPatientPhone(dto.getPatientPhone());
        existing.setInsuranceCompany(dto.getInsuranceCompany());
        existing.setDescription(dto.getDescription());
        existing.setAmount(dto.getAmount());
        existing.setCareType(dto.getCareType());
        existing.setServiceCode(dto.getServiceCode());
        existing.setServiceName(dto.getServiceName());

        Claim updated = claimService.updateClaim(id, existing);
        return ResponseEntity.ok(ApiResponse.ok(claimMapper.toResponseDto(updated), "Claim updated successfully."));
    }

    @PatchMapping("/claims/{id}/status")
    public ResponseEntity<ApiResponse<ClaimResponseDto>> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateStatusRequestDto dto) {
        Claim updated = claimService.updateStatus(id, dto.getStatus(), dto.getRejectionReason());

        if (dto.getStatus() == ClaimStatus.APPROVED) {
            metricsService.recordClaimApproved();
        } else if (dto.getStatus() == ClaimStatus.REJECTED) {
            metricsService.recordClaimRejected();
        }

        return ResponseEntity.ok(ApiResponse.ok(claimMapper.toResponseDto(updated), "Status updated successfully."));
    }

    @DeleteMapping("/claims/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteClaim(@PathVariable Long id) {
        claimService.deleteClaim(id);
        return ResponseEntity.ok(ApiResponse.ok(null, "Claim deleted successfully."));
    }

    // ── OCR Prefill / Preview ────────────────────────────────────────────────

    @PostMapping(value = "/claims/ocr-prefill", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<OcrResultDto>> prefillClaimFromDocument(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(ApiResponse.error("File is empty. Please upload a valid PDF."));
        }

        Timer.Sample sample = metricsService.startTimer();
        try {
            String fileUrl = fileStorageService.storeFile(file);
            String fileName = fileUrl.substring(fileUrl.lastIndexOf('/') + 1);
            File pdfFile = fileStorageService.loadFileAsResource(fileName).getFile();
            OcrResultDto result = ocrService.analyzeDocumentPreview(pdfFile, fileUrl);
            metricsService.recordOcrSuccess();
            return ResponseEntity.ok(ApiResponse.ok(result));
        } catch (Exception e) {
            log.error("OCR prefill failed", e);
            metricsService.recordOcrFailure();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to scan the uploaded document. Please try again with a readable PDF invoice."));
        } finally {
            metricsService.recordProcessingTime(sample, "ocrPrefill");
        }
    }

    @PostMapping(value = "/claims/{id}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ClaimResponseDto>> uploadClaimAttachments(
            @PathVariable Long id,
            @RequestParam("files") List<MultipartFile> files) {

        if (files == null || files.isEmpty()) {
            return ResponseEntity.badRequest().body(ApiResponse.error("At least one file must be provided."));
        }

        Claim claim = claimService.getClaimById(id);
        List<String> uploadedUrls = new ArrayList<>();

        for (MultipartFile file : files) {
            if (file != null && !file.isEmpty()) {
                uploadedUrls.add(fileStorageService.storeFile(file));
            }
        }

        if (uploadedUrls.isEmpty()) {
            return ResponseEntity.badRequest().body(ApiResponse.error("No valid files were uploaded."));
        }

        if (claim.getAttachmentUrls() == null) {
            claim.setAttachmentUrls(new ArrayList<>());
        }
        claim.getAttachmentUrls().addAll(uploadedUrls);

        Claim saved = claimService.save(claim);
        
        // Auto-verify documents on upload - flag if invalid
        OcrResultDto ocrResult = ocrService.verifyDocumentsPhase(saved);
        if (!ocrResult.isVerified()) {
            saved.setStatus(ClaimStatus.FLAGGED);
            saved.setAiFraudReason("OCR: " + ocrResult.getAnalysisNotes());
            saved = claimService.save(saved);
            log.warn("Claim {} auto-flagged during attachment upload: {}", saved.getId(), ocrResult.getAnalysisNotes());
            return ResponseEntity.ok(ApiResponse.ok(claimMapper.toResponseDto(saved), "Invalid document - claim flagged for review."));
        }
        
        return ResponseEntity.ok(ApiResponse.ok(claimMapper.toResponseDto(saved), "Attachments uploaded successfully."));
    }

    // ── OCR Verification ─────────────────────────────────────────────────────

    @PostMapping("/claims/{id}/verify-ocr")
    public ResponseEntity<ApiResponse<OcrResultDto>> verifyOcr(@PathVariable Long id) {
        Claim claim = claimService.getClaimById(id);
        OcrResultDto result = ocrService.verifyDocumentsPhase(claim);
        if (!result.isVerified()) {
            claim.setStatus(ClaimStatus.FLAGGED);
            claim.setAiFraudReason("OCR: " + result.getAnalysisNotes());
            claimService.save(claim);
            metricsService.recordClaimFlagged();
        }
        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    // ── Approve & Generate Payment Intent (Refund Flow) ───────────────────────

    @PostMapping("/claims/{id}/approve-refund")
    public ResponseEntity<ApiResponse<Map<String, String>>> approveRefund(
            @PathVariable Long id,
            @Valid @RequestBody ApproveRefundRequestDto req) {

        Claim claim = claimService.getClaimById(id);

        if (Boolean.TRUE.equals(claim.getIsPaid())) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(ApiResponse.error("This refund has already been processed."));
        }

        BigDecimal refundAmt = req.getRefundAmount() != null
                ? req.getRefundAmount()
                : (claim.getApprovedAmount() != null ? claim.getApprovedAmount() : claim.getAmount());

        claim.setRefundAmount(refundAmt);
        claim.setStatus(ClaimStatus.APPROVED);
        if (req.getAgentNotes() != null && !req.getAgentNotes().isBlank()) {
            claim.setAgentNotes(req.getAgentNotes());
        }
        claimService.save(claim);

        Map<String, String> paymentResult = paymentService.createPaymentIntent(
                refundAmt,
                "eur",
                claim.getId(),
                claim.getPatientName() != null ? claim.getPatientName() : "Patient"
        );

        claim.setStripePaymentIntentId(paymentResult.get("payment_intent_id"));
        claimService.save(claim);

        metricsService.recordClaimApproved();
        return ResponseEntity.ok(ApiResponse.ok(paymentResult, "Refund approved and payment intent created."));
    }

    // ── Mark Paid ─────────────────────────────────────────────────────────────

    @PatchMapping("/claims/{id}/mark-paid")
    public ResponseEntity<ApiResponse<ClaimResponseDto>> markPaid(@PathVariable Long id) {
        Claim claim = claimService.getClaimById(id);

        if (Boolean.TRUE.equals(claim.getIsPaid())) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(ApiResponse.error("Claim is already marked as paid."));
        }

        claim.setIsPaid(true);
        claim.setStatus(ClaimStatus.PAID);
        claim.setPaymentDate(LocalDateTime.now());
        Claim saved = claimService.save(claim);
        return ResponseEntity.ok(ApiResponse.ok(claimMapper.toResponseDto(saved), "Claim marked as paid."));
    }

    // ── Unflag ────────────────────────────────────────────────────────────────

    @PatchMapping("/claims/{id}/unflag")
    public ResponseEntity<ApiResponse<ClaimResponseDto>> unflagClaim(@PathVariable Long id) {
        Claim claim = claimService.getClaimById(id);
        claim.setStatus(ClaimStatus.PENDING);
        claim.setAiFraudReason(null);
        claim.setAiRiskScore(null);
        Claim saved = claimService.save(claim);
        return ResponseEntity.ok(ApiResponse.ok(claimMapper.toResponseDto(saved), "Claim unflagged successfully."));
    }

    // ── Bulk Approve ─────────────────────────────────────────────────────────

    @PostMapping("/claims/bulk-approve")
    public ResponseEntity<ApiResponse<BulkApproveResultDto>> bulkApprove(@RequestBody List<Long> ids) {
        List<ClaimResponseDto> approved = new ArrayList<>();
        List<BulkApproveResultDto.FailedClaimDto> failed = new ArrayList<>();

        for (Long cid : ids) {
            try {
                Claim c = claimService.getClaimById(cid);
                if (c.getStatus() == ClaimStatus.FLAGGED || c.getStatus() == ClaimStatus.PAID) {
                    failed.add(BulkApproveResultDto.FailedClaimDto.builder()
                            .claimId(cid)
                            .reason("Cannot approve claim with status " + c.getStatus())
                            .build());
                } else {
                    c.setStatus(ClaimStatus.APPROVED);
                    claimService.save(c);
                    approved.add(claimMapper.toResponseDto(c));
                }
            } catch (Exception e) {
                failed.add(BulkApproveResultDto.FailedClaimDto.builder()
                        .claimId(cid)
                        .reason(e.getMessage())
                        .build());
            }
        }

        BulkApproveResultDto result = BulkApproveResultDto.builder()
                .approved(approved)
                .failed(failed)
                .build();

        return ResponseEntity.ok(ApiResponse.ok(result,
                String.format("Bulk approve complete: %d approved, %d failed.", approved.size(), failed.size())));
    }

    // ── Export SEPA Payouts ──────────────────────────────────────────────────
    @GetMapping("/claims/export-payouts")
    public ResponseEntity<byte[]> exportPayoutsCsv() {
        List<Claim> approvedClaims = claimService.getClaimsByStatus(ClaimStatus.APPROVED);
        StringBuilder csv = new StringBuilder("Claim ID,Patient Name,Dependent,Care Type,Amount,IBAN,Bank,Account Holder\n");

        for (Claim c : approvedClaims) {
            String iban = "N/A";
            String bank = "N/A";
            String holder = "N/A";
            if (c.getPatientId() != null) {
                var accountOpt = bankAccountRepository.findByUserId(c.getPatientId());
                if (accountOpt.isPresent()) {
                    var acc = accountOpt.get();
                    iban = acc.getIban();
                    bank = acc.getBankName();
                    holder = acc.getAccountHolderName();
                }
            }
            csv.append(c.getId()).append(",")
               .append(c.getPatientName() != null ? c.getPatientName().replace(",", " ") : "").append(",")
               .append(c.getDependentName() != null ? c.getDependentName().replace(",", " ") : "").append(",")
               .append(c.getCareType()).append(",")
               .append(c.getAmount()).append(",")
               .append(iban).append(",")
               .append(bank).append(",")
               .append(holder)
               .append("\n");
        }

        byte[] bytes = csv.toString().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=payout_batch.csv")
                .contentType(org.springframework.http.MediaType.parseMediaType("text/csv"))
                .body(bytes);
    }

    // ── Actuarial Predictive Stats ───────────────────────────────────────────
    @GetMapping("/stats/agency-overview")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAgencyOverview() {
        List<Claim> claims = claimService.getAllClaims();
        Map<String, Object> stats = new java.util.HashMap<>();

        BigDecimal pendingSum = claims.stream()
            .filter(c -> c.getStatus() == ClaimStatus.PENDING)
            .map(c -> c.getAmount() != null ? c.getAmount() : BigDecimal.ZERO)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal forecast = pendingSum.multiply(new BigDecimal("0.8")).setScale(2, java.math.RoundingMode.HALF_UP);
        stats.put("provisionForecast", forecast);

        Map<String, BigDecimal> doctorBilling = new java.util.HashMap<>();
        for (Claim c : claims) {
            if (c.getDoctorId() != null && c.getAmount() != null) {
                doctorBilling.put(c.getDoctorId(), doctorBilling.getOrDefault(c.getDoctorId(), BigDecimal.ZERO).add(c.getAmount()));
            }
        }

        List<Map<String, Object>> anomalies = doctorBilling.entrySet().stream()
            .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
            .limit(5)
            .map(e -> {
                Map<String, Object> map = new java.util.HashMap<>();
                map.put("doctorId", e.getKey());
                map.put("totalBilled", e.getValue());
                return map;
            })
            .toList();

        stats.put("topBillingDoctors", anomalies);
        return ResponseEntity.ok(ApiResponse.ok(stats));
    }
}
