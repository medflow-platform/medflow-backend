package com.medflow.hospitalservice.controller;

import com.medflow.hospitalservice.dto.AutoAssignResultDTO;
import com.medflow.hospitalservice.security.JwtClaimsExtractor;
import com.medflow.hospitalservice.service.AutoAssignService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * REST Controller for automatic staff-to-room assignment
 * 
 * Endpoints:
 * - POST /api/rooms/auto-assign: Trigger automatic staff assignment
 */
@Slf4j
@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class AutoAssignController {

    private final AutoAssignService autoAssignService;
    private final JwtClaimsExtractor jwtClaimsExtractor;

    /**
     * Endpoint: POST /api/rooms/auto-assign
     * 
     * Triggers the automatic staff-to-room assignment process
     * 
     * Flow:
     * 1. Extract hospital ID from JWT token
     * 2. Call AutoAssignService to orchestrate assignment
     * 3. Return the result (assignments and alerts created)
     * 
     * Response:
     * {
     * "status": "SUCCESS" or "FAILURE",
     * "assignments": [...],
     * "alertsCreated": number,
     * "message": "description"
     * }
     */
    @PostMapping("/auto-assign")
    public ResponseEntity<AutoAssignResultDTO> autoAssignStaff() {
        log.info("Received auto-assign request");

        try {
            // Extract hospital ID from JWT token
            UUID hospitalId = jwtClaimsExtractor.getRequiredHospitalId();
            log.debug("Auto-assign request for hospital: {}", hospitalId);

            // Execute auto-assignment
            AutoAssignResultDTO result = autoAssignService.autoAssignStaffToRooms(hospitalId);

            // Determine HTTP status based on result
            HttpStatus httpStatus = "SUCCESS".equals(result.getStatus()) ? HttpStatus.OK
                    : HttpStatus.INTERNAL_SERVER_ERROR;

            log.info("Auto-assign completed with status: {}", result.getStatus());

            return ResponseEntity
                    .status(httpStatus)
                    .body(result);

        } catch (SecurityException e) {
            log.error("Security error in auto-assign request", e);
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(AutoAssignResultDTO.builder()
                            .status("FAILURE")
                            .errorMessage("Unauthorized: " + e.getMessage())
                            .message("Auto-assignment failed: unauthorized")
                            .build());

        } catch (Exception e) {
            log.error("Error during auto-assignment", e);
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(AutoAssignResultDTO.builder()
                            .status("FAILURE")
                            .errorMessage(e.getMessage())
                            .message("Auto-assignment failed: " + e.getMessage())
                            .build());
        }
    }

    @PostMapping("/{roomId}/auto-assign")
    public ResponseEntity<AutoAssignResultDTO> autoAssignRoom(@PathVariable UUID roomId) {
        log.info("Received room auto-assign request for room: {}", roomId);

        try {
            UUID hospitalId = jwtClaimsExtractor.getRequiredHospitalId();
            AutoAssignResultDTO result = autoAssignService.autoAssignStaffToRoom(hospitalId, roomId);

            HttpStatus httpStatus = "SUCCESS".equals(result.getStatus()) ? HttpStatus.OK
                    : HttpStatus.INTERNAL_SERVER_ERROR;

            return ResponseEntity
                    .status(httpStatus)
                    .body(result);

        } catch (SecurityException e) {
            log.error("Security error in room auto-assign request", e);
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(AutoAssignResultDTO.builder()
                            .status("FAILURE")
                            .errorMessage("Unauthorized: " + e.getMessage())
                            .message("Room auto-assignment failed: unauthorized")
                            .build());

        } catch (Exception e) {
            log.error("Error during room auto-assignment", e);
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(AutoAssignResultDTO.builder()
                            .status("FAILURE")
                            .errorMessage(e.getMessage())
                            .message("Room auto-assignment failed: " + e.getMessage())
                            .build());
        }
    }
}
