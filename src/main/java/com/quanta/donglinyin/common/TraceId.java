package com.quanta.donglinyin.common;

import java.util.UUID;

public final class TraceId {
    private static final ThreadLocal<String> CURRENT = new ThreadLocal<>();

    private TraceId() {
    }

    public static String next() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    }

    public static void set(String traceId) {
        CURRENT.set(traceId);
    }

    public static String current() {
        String value = CURRENT.get();
        return value == null ? next() : value;
    }

    public static void clear() {
        CURRENT.remove();
    }
}
