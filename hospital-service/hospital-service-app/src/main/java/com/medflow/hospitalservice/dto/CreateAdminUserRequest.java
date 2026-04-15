package com.medflow.hospitalservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateAdminUserRequest {
    private String email;
    private String firstName;
    private String lastName;
    private String role;
    private String hospitalId;
}
