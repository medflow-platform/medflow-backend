package com.medflow.hospitalservice.controller;

import com.medflow.hospitalservice.dto.BedRequest;
import com.medflow.hospitalservice.dto.BedResponse;
import com.medflow.hospitalservice.entity.Room;
import com.medflow.hospitalservice.entity.enums.BedStatus;
import com.medflow.hospitalservice.mapper.BedMapper;
import com.medflow.hospitalservice.security.AdminAuthorization;
import com.medflow.hospitalservice.service.BedService;
import com.medflow.hospitalservice.service.RoomService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/beds")
@RequiredArgsConstructor
public class BedController {

    private final BedService bedService;
    private final RoomService roomService;

    @PreAuthorize(AdminAuthorization.ADMIN_ROLES)
    @PostMapping
    @Transactional
    public ResponseEntity<?> create(@Valid @RequestBody BedRequest request) {
        Room room = roomService.getById(request.getRoomId());
        int bedCount = request.getBedCount() == null ? 1 : request.getBedCount();

        if (bedCount == 1) {
            BedResponse response = BedMapper.toResponse(
                    bedService.create(BedMapper.toEntity(request, room)));
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        }

        List<BedResponse> responses = new java.util.ArrayList<>();
        for (int index = 0; index < bedCount; index++) {
            BedRequest itemRequest = BedRequest.builder()
                    .label(generateBedLabel(request.getLabel(), index))
                    .status(request.getStatus())
                    .type(request.getType())
                    .notes(request.getNotes())
                    .x(resolveBulkBedX(request, index))
                    .y(resolveBulkBedY(request, index))
                    .width(request.getWidth())
                    .height(request.getHeight())
                    .roomId(request.getRoomId())
                    .build();

            responses.add(BedMapper.toResponse(
                    bedService.create(BedMapper.toEntity(itemRequest, room))));
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(responses);
    }

    @PreAuthorize("hasAnyRole('STAFF_ADMIN','HOSPITAL','DOCTOR','NURSE')")
    @GetMapping
    public ResponseEntity<List<BedResponse>> getAll() {
        List<BedResponse> response = bedService.getAll().stream()
                .map(BedMapper::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasAnyRole('STAFF_ADMIN','HOSPITAL','DOCTOR','NURSE')")
    @GetMapping("/{id}")
    public ResponseEntity<BedResponse> getById(@PathVariable UUID id) {
        BedResponse response = BedMapper.toResponse(bedService.getById(id));
        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasAnyRole('STAFF_ADMIN','HOSPITAL','DOCTOR','NURSE')")
    @GetMapping("/room/{roomId}")
    public ResponseEntity<List<BedResponse>> getByRoom(@PathVariable UUID roomId) {
        Room room = roomService.getById(roomId);
        List<BedResponse> response = bedService.getByRoom(room).stream()
                .map(BedMapper::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasAnyRole('STAFF_ADMIN','HOSPITAL','DOCTOR','NURSE')")
    @GetMapping("/room/{roomId}/occupied")
    public ResponseEntity<List<BedResponse>> getOccupiedByRoom(@PathVariable UUID roomId) {
        Room room = roomService.getById(roomId);
        List<BedResponse> response = bedService.getByRoom(room).stream()
                .filter(bed -> bed.getStatus() == BedStatus.OCCUPIED)
                .map(BedMapper::toResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }

    @PreAuthorize(AdminAuthorization.ADMIN_ROLES)
    @PutMapping("/{id}")
    public ResponseEntity<BedResponse> update(@PathVariable UUID id, @Valid @RequestBody BedRequest request) {
        Room room = roomService.getById(request.getRoomId());
        BedResponse response = BedMapper.toResponse(
                bedService.update(id, BedMapper.toEntity(request, room)));
        return ResponseEntity.ok(response);
    }

    @PreAuthorize(AdminAuthorization.ADMIN_ROLES)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        bedService.delete(id);
        return ResponseEntity.noContent().build();
    }

    private String generateBedLabel(String baseLabel, int index) {
        String trimmed = baseLabel == null ? "" : baseLabel.trim();
        if (index == 0) {
            return trimmed;
        }

        Matcher matcher = Pattern.compile("^(.*?)(\\d+)$").matcher(trimmed);
        if (!matcher.matches()) {
            return trimmed + "-" + (index + 1);
        }

        String prefix = matcher.group(1);
        String digits = matcher.group(2);
        long nextValue = Long.parseLong(digits) + index;
        String formatted = String.format("%0" + digits.length() + "d", nextValue);
        return prefix + formatted;
    }

    private Double resolveBulkBedX(BedRequest request, int index) {
        if (request.getX() == null || index == 0) {
            return request.getX();
        }

        double width = request.getWidth() != null ? request.getWidth() : 140.0;
        double gap = 24.0;
        int columns = 4;
        int columnIndex = index % columns;
        return request.getX() + (columnIndex * (width + gap));
    }

    private Double resolveBulkBedY(BedRequest request, int index) {
        if (request.getY() == null || index == 0) {
            return request.getY();
        }

        double height = request.getHeight() != null ? request.getHeight() : 180.0;
        double gap = 24.0;
        int columns = 4;
        int rowIndex = index / columns;
        return request.getY() + (rowIndex * (height + gap));
    }
}
