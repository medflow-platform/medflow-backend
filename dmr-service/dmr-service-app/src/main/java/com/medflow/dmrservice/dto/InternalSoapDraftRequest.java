package com.medflow.dmrservice.dto;

import lombok.Data;

@Data
public class InternalSoapDraftRequest {
    private String transcript;
    private String contextNotes;
    private Boolean debugMode;
}
