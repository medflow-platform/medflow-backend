package com.medflow.hospitalservice.service;

import lombok.AllArgsConstructor;
import lombok.Data;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ChatConversationMemoryService {

    private final Map<String, ConversationState> memory = new ConcurrentHashMap<>();

    public ConversationState getState(String key) {
        return memory.get(key);
    }

    public void putState(String key, String lastIntent, Map<String, Object> lastData) {
        memory.put(key, new ConversationState(lastIntent, lastData));
    }

    @Data
    @AllArgsConstructor
    public static class ConversationState {
        private String lastIntent;
        private Map<String, Object> lastData;
    }
}
