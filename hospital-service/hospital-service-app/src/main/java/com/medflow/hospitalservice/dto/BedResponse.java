package com.medflow.hospitalservice.dto;

import com.medflow.hospitalservice.entity.enums.BedStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BedResponse {

    private UUID id;
    private String bedNumber;
    private BedStatus status;
    private Double x;
    private Double y;
    private Double width;
    private Double height;
    private UUID roomId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
