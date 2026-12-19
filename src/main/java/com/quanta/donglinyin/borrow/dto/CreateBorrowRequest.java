package com.quanta.donglinyin.borrow.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

public record CreateBorrowRequest(
        @NotNull(message = "设备ID不能为空") Long equipmentId,
        @Min(value = 1, message = "借用数量至少为1") Integer quantity,
        @NotNull(message = "开始时间不能为空") OffsetDateTime startTime,
        @NotNull(message = "结束时间不能为空") OffsetDateTime endTime,
        @NotBlank(message = "借用用途不能为空") @Size(max = 200, message = "借用用途不能超过200字") String purpose
) {
}
