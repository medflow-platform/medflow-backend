package com.medflow.hospitalservice.dto;

import com.medflow.hospitalservice.entity.enums.RoomType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class RoomDTO {

    private Long id;

    @NotNull(message = "Hospital ID must not be null")
    private Long hospitalId;

    @NotNull(message = "Department ID must not be null")
    private Long departmentId;

    @NotBlank(message = "Room number is required")
    private String roomNumber;

    @NotNull(message = "Room type is required")
    private RoomType type;

    @NotNull(message = "Capacity must not be null")
    @Min(value = 1, message = "Capacity must be at least 1")
    private Integer capacity;

    private Integer currentOccupancy;
}
