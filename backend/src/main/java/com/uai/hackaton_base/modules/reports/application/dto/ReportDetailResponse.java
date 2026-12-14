package com.uai.hackaton_base.modules.reports.application.dto;

import com.uai.hackaton_base.modules.projects.application.dto.ProjectSummary;
import com.uai.hackaton_base.modules.users.application.dto.PersonSummary;

import java.time.Instant;
import java.util.List;

/** Un reporte completo: su resumen y todo lo que pasó en el periodo. */
public record ReportDetailResponse(
        Long id,
        ProjectSummary project,
        String name,
        Instant periodStart,
        Instant periodEnd,
        String summary,
        boolean aiGenerated,
        PersonSummary createdBy,
        Instant createdAt,
        ReportStats stats,
        List<RequirementProgress> progress,
        List<ClosedRequirement> closed,
        List<NewRequirement> created,
        List<OpenRisk> openRisks
) {
}
