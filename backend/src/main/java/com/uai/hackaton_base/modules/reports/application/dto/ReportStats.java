package com.uai.hackaton_base.modules.reports.application.dto;

/** Las cifras de un periodo. */
public record ReportStats(
        int updates,
        int requirementsWithProgress,
        int closed,
        int created,
        int openRisks,
        long mitigatedRisks
) {
}
