package com.uai.hackaton_base.modules.projects.application.dto;

import com.uai.hackaton_base.modules.users.domain.Role;
import com.uai.hackaton_base.modules.users.domain.User;

public record ProjectMember(Long id, String name, Role role, boolean active) {

    public static ProjectMember from(User user) {
        return new ProjectMember(user.getId(), user.getName(), user.getRole(), user.isActive());
    }
}
