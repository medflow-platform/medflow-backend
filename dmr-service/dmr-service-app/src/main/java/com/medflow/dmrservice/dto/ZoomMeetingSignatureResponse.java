package com.medflow.dmrservice.dto;

import lombok.Builder;
import lombok.Value;

import java.util.UUID;

@Value
@Builder
public class ZoomMeetingSignatureResponse {
    UUID consultationId;
    String meetingProvider;
    String meetingNumber;
    String passcode;
    String sdkKey;
    String signature;
    int role;
}
