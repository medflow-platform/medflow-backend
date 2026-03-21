package com.medflow.userservice.dto;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.medflow.userservice.entity.Role;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME,
    include = JsonTypeInfo.As.EXISTING_PROPERTY,
    property = "role",
    visible = true
)
@JsonSubTypes({
    @JsonSubTypes.Type(value = RegisterPatientRequest.class, name = "PATIENT"),
    @JsonSubTypes.Type(value = RegisterDoctorRequest.class, name = "DOCTOR"),
    @JsonSubTypes.Type(value = RegisterLaboratoryRequest.class, name = "LABO"),
    @JsonSubTypes.Type(value = RegisterHospitalRequest.class, name = "HOSPITAL"),
    @JsonSubTypes.Type(value = RegisterInsuranceRequest.class, name = "INSURANCE")
})
public abstract class BaseRegisterRequest {
    private String email;
    private String password;
    private Role role;
    private String phoneNumber;
}
