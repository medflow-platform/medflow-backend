package com.medflow.hospitalservice.mapper;

import com.medflow.hospitalservice.dto.BedRequest;
import com.medflow.hospitalservice.dto.BedResponse;
import com.medflow.hospitalservice.entity.Bed;
import com.medflow.hospitalservice.entity.Room;

public class BedMapper {

    public static Bed toEntity(BedRequest dto, Room room) {
        if (dto == null) {
            return null;
        }

        return Bed.builder()
                .bedNumber(dto.getBedNumber())
                .status(dto.getStatus())
                .room(room)
                .build();
    }

    public static BedResponse toResponse(Bed entity) {
        if (entity == null) {
            return null;
        }

        return BedResponse.builder()
                .id(entity.getId())
                .bedNumber(entity.getBedNumber())
                .status(entity.getStatus())
                .roomId(entity.getRoom() != null ? entity.getRoom().getId() : null)
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
