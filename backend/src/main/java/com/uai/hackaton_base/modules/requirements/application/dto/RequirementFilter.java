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
        LocalDate to
) {
}
