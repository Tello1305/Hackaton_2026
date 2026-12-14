package com.uai.hackaton_base.modules.users.application;

/** Aviso interno: se acaba de crear una cuenta. Otros módulos pueden reaccionar (por ejemplo, darle un proyecto). */
public record UserCreatedEvent(Long userId) {
}
