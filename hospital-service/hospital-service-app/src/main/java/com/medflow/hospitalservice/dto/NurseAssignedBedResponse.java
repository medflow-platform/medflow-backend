package com.medflow.hospitalservice.dto;

import com.medflow.hospitalservice.entity.enums.BedStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NurseAssignedBedResponse {

    private UUID bedId;
    private String bedNumber;
    private BedStatus bedStatus;
    private UUID roomId;
    private String roomNumber;
    private String departmentName;
}