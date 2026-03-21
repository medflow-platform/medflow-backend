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
    @JsonSubTypes.Type(value = PatientRequest.class, name = "PATIENT"),
    @JsonSubTypes.Type(value = DoctorRequest.class, name = "DOCTOR"),
    @JsonSubTypes.Type(value = LaboratoryRequest.class, name = "LABO"),
    @JsonSubTypes.Type(value = HospitalRequest.class, name = "HOSPITAL"),
    @JsonSubTypes.Type(value = InsuranceRequest.class, name = "INSURANCE")
})
public abstract class BaseUserRequest {
    private String email;
    private String password;
    private String phoneNumber;
    private String profilePictureUrl;
    private Role role;
}
