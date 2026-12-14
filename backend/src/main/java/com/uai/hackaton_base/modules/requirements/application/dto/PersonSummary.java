package com.uai.hackaton_base.modules.requirements.application.dto;

import com.uai.hackaton_base.modules.users.domain.User;

/** Lo mínimo de una persona para mostrar quién hizo algo. */
public record PersonSummary(Long id, String name) {

    public static PersonSummary from(User user) {
        return user == null ? null : new PersonSummary(user.getId(), user.getName());
    }
}
