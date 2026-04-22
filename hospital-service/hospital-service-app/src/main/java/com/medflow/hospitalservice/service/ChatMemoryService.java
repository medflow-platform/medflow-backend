package com.medflow.hospitalservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatMemoryService {

    private final RedisTemplate<String, Object> redisTemplate;

    private static final String PREFIX = "chat:user:";

    @SuppressWarnings("unchecked")
    public Map<String, Object> get(String userId) {
        Object data = redisTemplate.opsForValue().get(PREFIX + userId);
        Map<String, Object> result = data == null ? new HashMap<>() : (Map<String, Object>) data;
        log.info("Memory loaded for user {}: {}", userId, result);
        return result;
    }

    public void save(String userId, Map<String, Object> memory) {
        log.info("Memory updated for user {}: {}", userId, memory);
        redisTemplate.opsForValue().set(
                PREFIX + userId,
                memory,
                Duration.ofMinutes(30)
        );
    }

    public void clear(String userId) {
        redisTemplate.delete(PREFIX + userId);
    }
}
