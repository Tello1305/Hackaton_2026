package com.uai.hackaton_base.modules.auth.application.dto;

import com.uai.hackaton_base.modules.users.domain.Role;
import com.uai.hackaton_base.modules.users.domain.User;

public record AuthResponse(
        String token,
        UserSummary user
) {
    public record UserSummary(Long id, String name, String email, String phone, Role role) {
        public static UserSummary from(User user) {
            return new UserSummary(user.getId(), user.getName(), user.getEmail(), user.getPhone(), user.getRole());
        }
    }
}
