package com.medflow.hospitalservice.mapper;

import com.medflow.hospitalservice.dto.RoomRequest;
import com.medflow.hospitalservice.dto.RoomResponse;
import com.medflow.hospitalservice.entity.Department;
import com.medflow.hospitalservice.entity.Floor;
import com.medflow.hospitalservice.entity.Hospital;
import com.medflow.hospitalservice.entity.Room;

public class RoomMapper {

    public static Room toEntity(RoomRequest dto, Hospital hospital, Department department, Floor floor) {
        if (dto == null) {
            return null;
        }

        return Room.builder()
                .roomNumber(dto.getRoomNumber())
                .capacity(dto.getCapacity())
                .type(dto.getType())
                .status(dto.getStatus())
                .x(dto.getX())
                .y(dto.getY())
                .width(dto.getWidth())
                .height(dto.getHeight())
                .hospital(hospital)
                .department(department)
                .floor(floor)
                .build();
    }

    public static RoomResponse toResponse(Room entity) {
        if (entity == null) {
            return null;
        }

        return RoomResponse.builder()
                .id(entity.getId())
                .roomNumber(entity.getRoomNumber())
                .capacity(entity.getCapacity())
                .type(entity.getType())
                .status(entity.getStatus())
                .x(entity.getX())
                .y(entity.getY())
                .width(entity.getWidth())
                .height(entity.getHeight())
                .departmentId(entity.getDepartment() != null ? entity.getDepartment().getId() : null)
                .floorId(entity.getFloor() != null ? entity.getFloor().getId() : null)
                .hospitalId(entity.getHospital() != null ? entity.getHospital().getId() : null)
                .responsibleStaffId(entity.getResponsibleStaff() != null ? entity.getResponsibleStaff().getId() : null)
                .responsibleStaffName(entity.getResponsibleStaff() != null
                        ? ((entity.getResponsibleStaff().getFirstName() != null
                                ? entity.getResponsibleStaff().getFirstName()
                                : "")
                                + " "
                                + (entity.getResponsibleStaff().getLastName() != null
                                        ? entity.getResponsibleStaff().getLastName()
                                        : ""))
                                .trim()
                        : null)
                .build();
    }
}
