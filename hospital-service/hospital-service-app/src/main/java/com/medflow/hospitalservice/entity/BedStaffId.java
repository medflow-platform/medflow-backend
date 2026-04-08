package com.medflow.hospitalservice.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BedStaffId implements Serializable {
    private UUID bed;
    private UUID staff;
}
