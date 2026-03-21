package com.medflow.userservice.dto;

import lombok.*;
import lombok.experimental.SuperBuilder;
import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@ToString(callSuper = true)
public class PatientRequest extends BaseUserRequest {
    private String firstName;
    private String lastName;
    private LocalDate dateOfBirth;
    private String gender;
    private String bloodType;
    private String allergies;
    private String chronicDiseases;
    private Double height;
    private Double weight;
    private String emergencyContactName;
    private String emergencyContactPhone;
    private Long insuranceId;
    private Long primaryDoctorId;
}
