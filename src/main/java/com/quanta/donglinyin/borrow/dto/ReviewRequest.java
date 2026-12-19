package com.quanta.donglinyin.borrow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReviewRequest(
        @NotBlank(message = "审批决定不能为空") String decision,
        @Size(max = 200, message = "审批理由不能超过200字") String reason
) {
}
