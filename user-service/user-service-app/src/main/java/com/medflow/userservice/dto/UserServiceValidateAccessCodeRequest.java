package com.medflow.userservice.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UserServiceValidateAccessCodeRequest {
    private String code;
}
