package com.medflow.dmrservice.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class CreateZoomMeetingSignatureRequest {

    @NotNull
    private UUID actorId;
}
