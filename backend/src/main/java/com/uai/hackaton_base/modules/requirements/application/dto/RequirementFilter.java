package com.uai.hackaton_base.modules.requirements.application.dto;

import com.uai.hackaton_base.modules.requirements.domain.Priority;
import com.uai.hackaton_base.modules.requirements.domain.RequirementStatus;

import java.time.LocalDate;

/**
 * Filtros de la lista de requerimientos. Todos son opcionales.
 * Las fechas buscan requerimientos "con actividad" en el rango: registrados o con algún avance en esos días.
 */
public record RequirementFilter(
        String search,
        RequirementStatus status,
        Priority priority,
        LocalDate from,
        LocalDate to,
        /** Solo los de este proyecto. Vacío = todos los proyectos que la persona puede ver. */
        Long projectId,
        /** true = solo los cerrados que esperan la conformidad del cliente. */
        Boolean awaitingApproval
) {

    public RequirementFilter(String search, RequirementStatus status, Priority priority, LocalDate from, LocalDate to) {
        this(search, status, priority, from, to, null, null);
    }

    public RequirementFilter(String search, RequirementStatus status, Priority priority, LocalDate from, LocalDate to,
                             Long projectId) {
        this(search, status, priority, from, to, projectId, null);
    }
}
