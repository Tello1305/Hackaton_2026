package com.uai.hackaton_base.modules.reports.application;

import com.uai.hackaton_base.modules.projects.application.dto.ProjectSummary;
import com.uai.hackaton_base.modules.reports.application.dto.ClosedRequirement;
import com.uai.hackaton_base.modules.reports.application.dto.NewRequirement;
import com.uai.hackaton_base.modules.reports.application.dto.OpenRisk;
import com.uai.hackaton_base.modules.reports.application.dto.ReportStats;
import com.uai.hackaton_base.modules.reports.application.dto.RequirementProgress;

import java.time.Instant;
import java.util.List;

/** Todo lo que pasó en un periodo, leído del historial. Es la materia prima de un reporte. */
public record ReportFacts(
        ProjectSummary project,
        Instant periodStart,
        Instant periodEnd,
        ReportStats stats,
        List<RequirementProgress> progress,
        List<ClosedRequirement> closed,
        List<NewRequirement> created,
        List<OpenRisk> openRisks
) {

    /** false si en el periodo no hubo avances, cierres, requerimientos nuevos ni riesgos mitigados. */
    public boolean hasActivity() {
        return stats.updates() > 0 || stats.closed() > 0 || stats.created() > 0 || stats.mitigatedRisks() > 0;
    }
}
