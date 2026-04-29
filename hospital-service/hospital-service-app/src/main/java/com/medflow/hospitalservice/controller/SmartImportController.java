package com.medflow.hospitalservice.controller;

import com.medflow.hospitalservice.dto.ConfirmSmartImportRequest;
import com.medflow.hospitalservice.dto.ConfirmSmartImportResponse;
import com.medflow.hospitalservice.dto.SmartImportExtractResponse;
import com.medflow.hospitalservice.entity.Hospital;
import com.medflow.hospitalservice.security.JwtClaimsExtractor;
import com.medflow.hospitalservice.service.HospitalService;
import com.medflow.hospitalservice.service.SmartImportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/hospital/smart-import")
@RequiredArgsConstructor
@Slf4j
public class SmartImportController {

    private final SmartImportService smartImportService;
    private final HospitalService hospitalService;
    private final JwtClaimsExtractor jwtClaimsExtractor;

    private Hospital getAuthenticatedHospital() {
        UUID hospitalId = jwtClaimsExtractor.getRequiredHospitalId();
        return hospitalService.getById(hospitalId);
    }

    /**
     * Extract hospital structure from floor plan image/PDF using AI
     * 
     * @param file MultipartFile (PDF, PNG, JPG, JPEG)
     * @return Extracted floor and room structure
     */
    @PostMapping("/extract")
    public ResponseEntity<?> extractStructure(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "floorName", required = false) String floorName) {
        try {
            log.info("Received file for extraction: {}", file.getOriginalFilename());

            // Validate file
            if (file.isEmpty()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(SmartImportExtractResponse.builder()
                                .success(false)
                                .fileName(file.getOriginalFilename())
                                .floors(null)
                                .build());
            }

            String filename = file.getOriginalFilename();
            if (filename == null || (!filename.endsWith(".pdf") && !filename.endsWith(".png")
                    && !filename.endsWith(".jpg") && !filename.endsWith(".jpeg"))) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(SmartImportExtractResponse.builder()
                                .success(false)
                                .fileName(filename)
                                .floors(null)
                                .build());
            }

            // Call smart import service
            SmartImportExtractResponse response = smartImportService.extractStructure(file, floorName);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error during extraction: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(SmartImportExtractResponse.builder()
                            .success(false)
                            .fileName(file.getOriginalFilename())
                            .floors(null)
                            .build());
        }
    }

    /**
     * Confirm extracted structure and save to database
     * 
     * @param request Confirmed extracted structure with potential user
     *                modifications
     * @return Import confirmation result with statistics
     */
    @PostMapping("/confirm")
    public ResponseEntity<ConfirmSmartImportResponse> confirmImport(
            @RequestBody ConfirmSmartImportRequest request) {
        try {
            log.info("Confirming smart import for hospital");

            Hospital hospital = getAuthenticatedHospital();
            ConfirmSmartImportResponse response = smartImportService.confirmImport(request, hospital);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error during import confirmation: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ConfirmSmartImportResponse.builder()
                            .success(false)
                            .message("Import failed: " + e.getMessage())
                            .build());
        }
    }
}
