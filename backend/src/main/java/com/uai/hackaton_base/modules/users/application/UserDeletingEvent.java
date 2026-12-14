package com.uai.hackaton_base.modules.users.application;

/** Aviso interno: una cuenta está a punto de eliminarse. Otros módulos sueltan lo que la ata (por ejemplo, sus proyectos). */
public record UserDeletingEvent(Long userId) {
}
