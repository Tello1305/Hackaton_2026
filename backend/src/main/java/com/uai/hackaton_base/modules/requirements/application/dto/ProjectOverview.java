package com.uai.hackaton_base.modules.requirements.application.dto;

import com.uai.hackaton_base.modules.projects.application.dto.ProjectSummary;

import java.time.Instant;
import java.util.List;

/** Cómo va un conjunto de requerimientos en este momento: los de un proyecto o los de varios juntos. */
public record ProjectOverview(
        /** El proyecto al que se refieren las cifras, o vacío si suman varios proyectos. */
        ProjectSummary project,
        long total,
        long pending,
        long inProgress,
        long closed,
        /** De los cerrados, cuántos esperan todavía la conformidad del cliente. */
        long awaitingApproval,
        /** Promedio del porcentaje de avance de los requerimientos que no están cerrados. */
        int averageProgressOfOpen,
        long openRisks,
        /** Requerimientos abiertos que llevan varios días sin ninguna actividad. */
        List<RequirementResponse> withoutRecentActivity,
        int daysWithoutActivity,
        Instant lastActivityAt
) {
}
