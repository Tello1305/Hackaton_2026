package com.uai.hackaton_base.modules.reports.application.dto;

import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Datos para generar un reporte. Todo es opcional.
 * Sin fechas, el reporte cubre desde donde terminó el reporte anterior hasta este momento.
 */
public record ReportRequest(
        /** Proyecto del que se genera el reporte. Obligatorio. */
        Long projectId,

        @Size(max = 150, message = "El nombre admite hasta 150 caracteres")
        String name,
        LocalDate from,
        LocalDate to
) {
}
