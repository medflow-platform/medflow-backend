package com.medflow.userservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActivationTokenValidationResponse {

    private boolean valid;
    private String code;
    private String message;
    private String email;
    private String firstName;
    private String lastName;
    private LocalDateTime expiresAt;
}
