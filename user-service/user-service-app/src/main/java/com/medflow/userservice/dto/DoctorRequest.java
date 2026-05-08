package com.medflow.userservice.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.*;
import lombok.experimental.SuperBuilder;

@Data
@EqualsAndHashCode(callSuper = true)
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@ToString(callSuper = true)
public class DoctorRequest extends BaseUserRequest {
    @NotBlank(message = "First name is required", groups = { OnCreate.class, OnUpdate.class })
    @JsonAlias({ "firstname", "first_name" })
    private String firstName;

    @NotBlank(message = "Last name is required", groups = { OnCreate.class, OnUpdate.class })
    @JsonAlias({ "lastname", "last_name" })
    private String lastName;

    @NotBlank(message = "Specialization is required", groups = { OnCreate.class, OnUpdate.class })
    @JsonAlias({ "specialisation", "specialization_name", "specialty", "speciality" })
    private String specialization;

    @NotBlank(message = "License number is required", groups = { OnCreate.class, OnUpdate.class })
    @JsonAlias({ "license_number", "licenceNumber", "licence_number" })
    private String licenseNumber;

    @Min(value = 0, message = "Years of experience cannot be negative", groups = { OnCreate.class, OnUpdate.class })
    @JsonAlias({ "years_of_experience", "experienceYears", "experience_years" })
    private Integer yearsOfExperience;

    @JsonAlias({ "consultation_fee" })
    private Double consultationFee;

    @JsonAlias({ "bio" })
    private String biography;

    @JsonAlias({ "clinic_address" })
    private String clinicAddress;

    @JsonAlias({ "hospital_id" })
    private Long hospitalId;

    @JsonAlias({ "availability_schedule" })
    private String availabilitySchedule;
}
