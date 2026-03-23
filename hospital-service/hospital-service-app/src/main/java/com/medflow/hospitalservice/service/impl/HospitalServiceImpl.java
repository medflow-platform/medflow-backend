package com.medflow.hospitalservice.service.impl;

import com.medflow.hospitalservice.dto.AffiliationDTO;
import com.medflow.hospitalservice.dto.DepartmentDTO;
import com.medflow.hospitalservice.dto.RoomDTO;
import com.medflow.hospitalservice.entity.HospitalAffiliation;
import com.medflow.hospitalservice.entity.HospitalDepartment;
import com.medflow.hospitalservice.entity.Room;
import com.medflow.hospitalservice.entity.enums.AffiliationStatus;
import com.medflow.hospitalservice.exception.ResourceNotFoundException;
import com.medflow.hospitalservice.repository.HospitalAffiliationRepository;
import com.medflow.hospitalservice.repository.HospitalDepartmentRepository;
import com.medflow.hospitalservice.repository.RoomRepository;
import com.medflow.hospitalservice.service.HospitalService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class HospitalServiceImpl implements HospitalService {

    private final HospitalDepartmentRepository departmentRepository;
    private final HospitalAffiliationRepository affiliationRepository;
    private final RoomRepository roomRepository;

    @Override
    @Transactional
    public DepartmentDTO addDepartment(DepartmentDTO dto) {
        HospitalDepartment department = HospitalDepartment.builder()
                .hospitalId(dto.getHospitalId())
                .name(dto.getName())
                .description(dto.getDescription())
                .headDoctorId(dto.getHeadDoctorId())
                .build();
        return mapDeptToDTO(departmentRepository.save(department));
    }

    @Override
    public List<DepartmentDTO> getDepartmentsByHospitalId(Long hospitalId) {
        return departmentRepository.findByHospitalId(hospitalId).stream()
                .map(this::mapDeptToDTO)
                .collect(Collectors.toList());
    }

    @Override
    public DepartmentDTO getDepartmentById(Long id) {
        HospitalDepartment department = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found: " + id));
        return mapDeptToDTO(department);
    }

    @Override
    @Transactional
    public AffiliationDTO addAffiliation(AffiliationDTO dto) {
        HospitalDepartment department = departmentRepository.findById(dto.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found: " + dto.getDepartmentId()));

        HospitalAffiliation affiliation = HospitalAffiliation.builder()
                .hospitalId(dto.getHospitalId())
                .doctorId(dto.getDoctorId())
                .department(department)
                .joinedDate(dto.getJoinedDate() != null ? dto.getJoinedDate() : LocalDate.now())
                .status(AffiliationStatus.ACTIVE)
                .build();
                
        return mapAffiliationToDTO(affiliationRepository.save(affiliation));
    }

    @Override
    public List<AffiliationDTO> getAffiliationsByHospitalId(Long hospitalId) {
        return affiliationRepository.findByHospitalId(hospitalId).stream()
                .map(this::mapAffiliationToDTO)
                .collect(Collectors.toList());
    }

    @Override
    public List<AffiliationDTO> getAffiliationsByDoctorId(Long doctorId) {
        return affiliationRepository.findByDoctorId(doctorId).stream()
                .map(this::mapAffiliationToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public AffiliationDTO updateAffiliationStatus(Long id, AffiliationStatus status) {
        HospitalAffiliation affiliation = affiliationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Affiliation not found: " + id));
        affiliation.setStatus(status);
        return mapAffiliationToDTO(affiliationRepository.save(affiliation));
    }

    @Override
    @Transactional
    public RoomDTO addRoom(RoomDTO dto) {
        HospitalDepartment department = departmentRepository.findById(dto.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found: " + dto.getDepartmentId()));

        Room room = Room.builder()
                .hospitalId(dto.getHospitalId())
                .department(department)
                .roomNumber(dto.getRoomNumber())
                .type(dto.getType())
                .capacity(dto.getCapacity())
                .currentOccupancy(0)
                .build();
                
        return mapRoomToDTO(roomRepository.save(room));
    }

    @Override
    public List<RoomDTO> getRoomsByHospitalId(Long hospitalId) {
        return roomRepository.findByHospitalId(hospitalId).stream()
                .map(this::mapRoomToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public RoomDTO updateRoomOccupancy(Long id, Integer currentOccupancy) {
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found: " + id));
        room.setCurrentOccupancy(currentOccupancy);
        return mapRoomToDTO(roomRepository.save(room));
    }

    // Mappers
    private DepartmentDTO mapDeptToDTO(HospitalDepartment d) {
        DepartmentDTO dto = new DepartmentDTO();
        dto.setId(d.getId());
        dto.setHospitalId(d.getHospitalId());
        dto.setName(d.getName());
        dto.setDescription(d.getDescription());
        dto.setHeadDoctorId(d.getHeadDoctorId());
        return dto;
    }

    private AffiliationDTO mapAffiliationToDTO(HospitalAffiliation a) {
        AffiliationDTO dto = new AffiliationDTO();
        dto.setId(a.getId());
        dto.setHospitalId(a.getHospitalId());
        dto.setDoctorId(a.getDoctorId());
        dto.setDepartmentId(a.getDepartment().getId());
        dto.setJoinedDate(a.getJoinedDate());
        dto.setStatus(a.getStatus());
        dto.setCreatedAt(a.getCreatedAt());
        dto.setUpdatedAt(a.getUpdatedAt());
        return dto;
    }

    private RoomDTO mapRoomToDTO(Room r) {
        RoomDTO dto = new RoomDTO();
        dto.setId(r.getId());
        dto.setHospitalId(r.getHospitalId());
        dto.setDepartmentId(r.getDepartment().getId());
        dto.setRoomNumber(r.getRoomNumber());
        dto.setType(r.getType());
        dto.setCapacity(r.getCapacity());
        dto.setCurrentOccupancy(r.getCurrentOccupancy());
        return dto;
    }
}
