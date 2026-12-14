package com.uai.hackaton_base.modules.reports.application.dto;

import java.time.Instant;

/** Qué cubriría un reporte si se generara ahora, para mostrarlo antes de confirmar. */
public record ReportPreviewResponse(
        Instant periodStart,
        Instant periodEnd,
        ReportStats stats,
        boolean hasActivity,
        boolean aiAvailable
) {
}
