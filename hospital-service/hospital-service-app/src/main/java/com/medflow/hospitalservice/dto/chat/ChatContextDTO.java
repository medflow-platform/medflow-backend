package com.medflow.hospitalservice.dto.chat;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatContextDTO {
    private String page;
    private Object hospitalId;
    private UUID staffId;
}
