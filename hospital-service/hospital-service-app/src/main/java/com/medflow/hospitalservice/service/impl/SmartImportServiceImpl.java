package com.medflow.hospitalservice.service.impl;

import com.medflow.hospitalservice.dto.*;
import com.medflow.hospitalservice.entity.*;
import com.medflow.hospitalservice.entity.enums.BedStatus;
import com.medflow.hospitalservice.entity.enums.DepartmentStatus;
import com.medflow.hospitalservice.repository.BedRepository;
import com.medflow.hospitalservice.repository.DepartmentRepository;
import com.medflow.hospitalservice.repository.FloorRepository;
import com.medflow.hospitalservice.repository.RoomRepository;
import com.medflow.hospitalservice.service.MultipartInputStreamFileResource;
import com.medflow.hospitalservice.service.SmartImportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class SmartImportServiceImpl implements SmartImportService {

    private final RestTemplate restTemplate;
    private final FloorRepository floorRepository;
    private final RoomRepository roomRepository;
    private final BedRepository bedRepository;
    private final DepartmentRepository departmentRepository;
    private final ObjectMapper objectMapper;

    @Value("${smart-import.ai-service-url:http://localhost:8006}")
    private String aiServiceUrl;

    @Override
    public SmartImportExtractResponse extractStructure(MultipartFile file, String floorName) throws Exception {
        log.info("Extracting structure from file: {}", file.getOriginalFilename());
        System.out.println("Detected floor from filename: " + floorName);

        System.out.println("Sending file to FastAPI:");
        System.out.println("Name: " + file.getOriginalFilename());
        System.out.println("Size: " + file.getSize());

        String aiResponse = callFastApi(file);

        if (aiResponse == null || aiResponse.isBlank()) {
            log.error("FastAPI returned an empty response");
            return SmartImportExtractResponse.builder()
                    .success(false)
                    .fileName(file.getOriginalFilename())
                    .floors(null)
                    .build();
        }

        try {
            // Parse AI response
            SmartImportExtractResponse response = objectMapper.readValue(
                    aiResponse,
                    SmartImportExtractResponse.class);

            if (floorName != null
                    && !floorName.isBlank()
                    && !"Unknown Floor".equalsIgnoreCase(floorName)
                    && response.getFloors() != null) {
                response.getFloors().forEach(floor -> floor.setName(floorName));
            }

            log.info("Structure extraction successful: {} rooms found", response.getTotalRooms());
            return response;

        } catch (Exception e) {
            log.error("Error calling AI service: {}", e.getMessage(), e);
            return SmartImportExtractResponse.builder()
                    .success(false)
                    .fileName(file.getOriginalFilename())
                    .floors(null)
                    .build();
        }
    }

    private String callFastApi(MultipartFile file) throws IOException {
        String url = aiServiceUrl + "/extract-structure";

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new MultipartInputStreamFileResource(
                file.getInputStream(),
                file.getOriginalFilename()));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);

        ResponseEntity<String> response = restTemplate.postForEntity(
                url,
                requestEntity,
                String.class);

        System.out.println("FastAPI response: " + response.getBody());
        return response.getBody();
    }

    @Override
    @Transactional
    public ConfirmSmartImportResponse confirmImport(ConfirmSmartImportRequest request, Hospital hospital) {
        log.info("Confirming import for hospital: {}", hospital.getId());

        int floorsCreated = 0;
        int roomsCreated = 0;
        int bedsCreated = 0;

        // Process each floor
        for (ExtractedFloorDTO floorDTO : request.getFloors()) {
            // Create or get floor
            Floor floor = floorRepository.findByNameAndHospital(floorDTO.getName(), hospital)
                    .orElseGet(() -> {
                        Floor newFloor = Floor.builder()
                                .name(floorDTO.getName())
                                .hospital(hospital)
                                .build();
                        return floorRepository.save(newFloor);
                    });

            floorsCreated++;

            // Process each room in the floor
            for (ExtractedRoomDTO roomDTO : floorDTO.getRooms()) {
                // Get or create department
                Department department = departmentRepository
                        .findByNameAndHospital(roomDTO.getDepartment(), hospital)
                        .orElseGet(() -> {
                            Department newDept = Department.builder()
                                    .name(roomDTO.getDepartment())
                                    .hospital(hospital)
                                    .status(DepartmentStatus.ACTIVE)
                                    .build();
                            return departmentRepository.save(newDept);
                        });

                // Check if room already exists
                boolean roomExists = roomRepository.existsByRoomNumberAndFloorAndHospital(
                        roomDTO.getNumber() != null ? roomDTO.getNumber() : roomDTO.getName(),
                        floor,
                        hospital);

                if (!roomExists) {
                    // Create room
                    Room room = Room.builder()
                            .roomNumber(roomDTO.getNumber() != null ? roomDTO.getNumber() : roomDTO.getName())
                            .capacity(roomDTO.getBeds())
                            .floor(floor)
                            .department(department)
                            .hospital(hospital)
                            .build();

                    room = roomRepository.save(room);
                    roomsCreated++;

                    // Create beds for this room
                    for (int i = 1; i <= roomDTO.getBeds(); i++) {
                        Bed bed = Bed.builder()
                                .label(roomDTO.getName() + "-B" + i)
                                .room(room)
                                .status(BedStatus.FREE)
                                .build();
                        bedRepository.save(bed);
                        bedsCreated++;
                    }
                }
            }
        }

        log.info("Import confirmed: {} floors, {} rooms, {} beds", floorsCreated, roomsCreated, bedsCreated);

        return ConfirmSmartImportResponse.builder()
                .success(true)
                .message("Structure imported successfully")
                .floorsCreated(floorsCreated)
                .roomsCreated(roomsCreated)
                .bedsCreated(bedsCreated)
                .build();
    }
}
