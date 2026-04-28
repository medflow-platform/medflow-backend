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
    
    // In-memory fallback for when Redis is unavailable
    private final Map<String, Map<String, Object>> fallbackMemory = new java.util.concurrent.ConcurrentHashMap<>();

    @SuppressWarnings("unchecked")
    public Map<String, Object> get(String userId) {
        try {
            Object data = redisTemplate.opsForValue().get(PREFIX + userId);
            Map<String, Object> result = data == null ? new HashMap<>() : (Map<String, Object>) data;
            log.info("Memory loaded from Redis for user {}: {}", userId, result);
            return result;
        } catch (Exception e) {
            log.warn("Redis unavailable, falling back to in-memory for user {}: {}", userId, e.getMessage());
            return fallbackMemory.getOrDefault(userId, new HashMap<>());
        }
    }

    public void save(String userId, Map<String, Object> memory) {
        try {
            redisTemplate.opsForValue().set(
                    PREFIX + userId,
                    memory,
                    Duration.ofMinutes(30)
            );
            System.out.println(">>>>>>>>>> [REDIS STATUS] SAVED TO REDIS <<<<<<<<<<");
        } catch (Exception e) {
            System.out.println("!!!!!!!!!! [REDIS STATUS] SAVED TO FALLBACK MEMORY <<<<<<<<<<");
            fallbackMemory.put(userId, new HashMap<>(memory));
        }
    }

    public void clear(String userId) {
        try {
            redisTemplate.delete(PREFIX + userId);
        } catch (Exception e) {
            log.warn("Redis unavailable, clearing in-memory for user {}", userId);
        }
        fallbackMemory.remove(userId);
    }
}
