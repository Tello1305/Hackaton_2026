package com.uai.hackaton_base.modules.requirements.domain;

/** Lo que decide el cliente sobre un requerimiento que el equipo dio por terminado. */
public enum ReviewDecision {
    /** Da su conformidad: el requerimiento queda cerrado definitivamente. */
    APPROVED,
    /** Lo devuelve con un motivo: el requerimiento vuelve a estar en progreso. */
    RETURNED
}
