package com.medflow.dmrservice.dto;

import lombok.Builder;
import lombok.Value;

import java.time.LocalDateTime;
import java.util.UUID;

@Value
@Builder
public class OnlineConsultationStateResponse {
    UUID consultationId;
    boolean onlineConsultation;
    String meetingProvider;
    String callStatus;
    String meetingRoomId;
    LocalDateTime callStartedAt;
    LocalDateTime callEndedAt;
    String transcript;
    String soapNotes;
}
