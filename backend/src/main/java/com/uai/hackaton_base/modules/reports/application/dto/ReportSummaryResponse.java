package com.uai.hackaton_base.modules.reports.application.dto;

import com.uai.hackaton_base.modules.reports.domain.DeployReport;
import com.uai.hackaton_base.modules.requirements.application.dto.PersonSummary;

import java.time.Instant;

/** Un reporte tal como se ve en la lista. */
public record ReportSummaryResponse(
        Long id,
        String name,
        Instant periodStart,
        Instant periodEnd,
        boolean aiGenerated,
        int updatesCount,
        int requirementsCount,
        int closedCount,
        int openRisksCount,
        PersonSummary createdBy,
        Instant createdAt
) {

    public static ReportSummaryResponse from(DeployReport report) {
        return new ReportSummaryResponse(
                report.getId(),
                report.getName(),
                report.getPeriodStart(),
                report.getPeriodEnd(),
                report.isAiGenerated(),
                report.getUpdatesCount(),
                report.getRequirementsCount(),
                report.getClosedCount(),
                report.getOpenRisksCount(),
                PersonSummary.from(report.getCreatedBy()),
                report.getCreatedAt());
    }
}
