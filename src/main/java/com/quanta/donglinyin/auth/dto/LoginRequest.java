package com.quanta.donglinyin.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "用户名不能为空") @Size(min = 4, max = 32, message = "用户名长度须为4到32位") String username,
        @NotBlank(message = "密码不能为空") @Size(min = 6, max = 64, message = "密码长度须为6到64位") String password
) {
}
