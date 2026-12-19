package com.quanta.donglinyin.common;

import com.quanta.donglinyin.common.error.BusinessException;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public final class TimeUtils {
    public static final ZoneOffset RESPONSE_OFFSET = ZoneOffset.ofHours(8);

    private TimeUtils() {
    }

    public static String iso(Instant instant) {
        return instant == null ? null : OffsetDateTime.ofInstant(instant, RESPONSE_OFFSET)
                .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
    }

    public static Instant parse(String value) {
        try {
            return OffsetDateTime.parse(value, DateTimeFormatter.ISO_OFFSET_DATE_TIME).toInstant();
        } catch (DateTimeParseException | NullPointerException ex) {
            throw BusinessException.badRequest("VALIDATION_FAILED", "时间必须使用带偏移的 ISO-8601 格式");
        }
    }
}
