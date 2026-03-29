package com.medflow.userservice.dto;

import lombok.*;
import lombok.experimental.SuperBuilder;

@Data
@EqualsAndHashCode(callSuper = true)
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class PharmacistUserResponse extends BaseUserResponse {

    private String pharmacyName;
    private String licenseNumber;
}
