package com.quanta.donglinyin.auth.dto;

import com.quanta.donglinyin.auth.Role;

public record LoginResponse(String accessToken, String tokenType, long expiresIn, UserInfo userInfo) {
    public record UserInfo(Long id, String username, Role role) {
    }
}
