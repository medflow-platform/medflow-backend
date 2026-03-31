package com.medflow.userservice.dto;

import lombok.*;
import lombok.experimental.SuperBuilder;

@Data
@EqualsAndHashCode(callSuper = true)
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class CentralPharmacyUserResponse extends BaseUserResponse {

    private String institutionName;
    private String headquarters;
}
