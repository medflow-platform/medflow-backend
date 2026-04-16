package com.medflow.userservice.dto;

import lombok.Data;

@Data
public class InternalSoapDraftRequest {
    private String transcript;
    private String contextNotes;
    private Boolean debugMode;
}
