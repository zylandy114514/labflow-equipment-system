package com.quanta.donglinyin.idempotency;

public record CreationResult<T>(T data, boolean replayed) {
}
