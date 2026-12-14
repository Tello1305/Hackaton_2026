package com.uai.hackaton_base.modules.requirements.application.dto;

import java.time.Instant;
import java.util.List;

/** Cómo va el conjunto de requerimientos en este momento. */
public record ProjectOverview(
        long total,
        long pending,
        long inProgress,
        long closed,
        /** Promedio del porcentaje de avance de los requerimientos que no están cerrados. */
        int averageProgressOfOpen,
        long openRisks,
        /** Requerimientos abiertos que llevan varios días sin ninguna actividad. */
        List<RequirementResponse> withoutRecentActivity,
        int daysWithoutActivity,
        Instant lastActivityAt
) {
}
