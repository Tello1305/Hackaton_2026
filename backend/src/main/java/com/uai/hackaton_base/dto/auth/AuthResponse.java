package com.uai.hackaton_base.dto.auth;

import com.uai.hackaton_base.entity.Role;
import com.uai.hackaton_base.entity.User;

public record AuthResponse(
        String token,
        UserSummary user
) {
    public record UserSummary(Long id, String name, String email, Role role) {
        public static UserSummary from(User user) {
            return new UserSummary(user.getId(), user.getName(), user.getEmail(), user.getRole());
        }
    }
}
