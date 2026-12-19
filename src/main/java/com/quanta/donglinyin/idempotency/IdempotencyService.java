package com.quanta.donglinyin.idempotency;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.quanta.donglinyin.auth.CurrentUser;
import com.quanta.donglinyin.common.error.BusinessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.function.Supplier;

@Service
public class IdempotencyService {
    private final IdempotencyRepository repository;
    private final ObjectMapper objectMapper;

    public IdempotencyService(IdempotencyRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public <T> CreationResult<T> execute(CurrentUser user, String key, String operation, Object request,
                                         Class<T> responseType, Supplier<T> action) {
        if (key == null || key.isBlank()) {
            throw BusinessException.badRequest("IDEMPOTENCY_KEY_REQUIRED", "创建操作必须提供 Idempotency-Key");
        }
        if (key.length() > 128) {
            throw BusinessException.badRequest("VALIDATION_FAILED", "Idempotency-Key 不能超过128位");
        }
        String requestHash = hash(operation + "\n" + toJson(request));
        var existing = repository.findByUserIdAndKeyValue(user.id(), key);
        if (existing.isPresent()) {
            IdempotencyRecordEntity record = existing.get();
            if (Duration.between(record.getCreatedAt(), Instant.now()).compareTo(Duration.ofHours(24)) >= 0) {
                repository.delete(record);
            } else {
                if (!record.getRequestHash().equals(requestHash)) {
                    throw BusinessException.conflict("IDEMPOTENCY_KEY_CONFLICT", "同一幂等键不能用于不同请求体");
                }
                return new CreationResult<>(fromJson(record.getResponseJson(), responseType), true);
            }
        }

        T response = action.get();
        repository.save(new IdempotencyRecordEntity(user.id(), key, requestHash, toJson(response), Instant.now()));
        return new CreationResult<>(response, false);
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("无法序列化幂等请求或响应", ex);
        }
    }

    private <T> T fromJson(String value, Class<T> type) {
        try {
            return objectMapper.readValue(value, type);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("无法读取幂等响应", ex);
        }
    }

    private String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
