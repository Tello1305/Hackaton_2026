package com.uai.hackaton_base.modules.requirements.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Estado de un requerimiento. Cambia solo:
 * PENDING (recién pedido) -> IN_PROGRESS (ya tiene un avance) -> CLOSED (cerrado por el equipo).
 */
@Getter
@RequiredArgsConstructor
public enum RequirementStatus {
    PENDING("Pendiente"),
    IN_PROGRESS("En progreso"),
    CLOSED("Cerrado");

    private final String label;
}
