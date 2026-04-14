package com.medflow.hospitalservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExplainAssignmentStats {

    private int overloadedStaffCount;

    private int roomsWithoutNurses;

    private List<String> checkedConstraints;
}
