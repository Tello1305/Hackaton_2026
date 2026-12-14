package com.uai.hackaton_base.modules.requirements.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Prioridad que el cliente le da a un requerimiento. */
@Getter
@RequiredArgsConstructor
public enum Priority {
    HIGH("Alta"),
    MEDIUM("Media"),
    LOW("Baja");

    private final String label;
}
