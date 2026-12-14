package com.uai.hackaton_base.modules.requirements.application.dto;

import com.uai.hackaton_base.modules.projects.application.dto.ProjectSummary;
import com.uai.hackaton_base.modules.users.application.dto.PersonSummary;
import com.uai.hackaton_base.modules.requirements.domain.Priority;
import com.uai.hackaton_base.modules.requirements.domain.RequirementStatus;

import java.time.Instant;
import java.util.List;

/** Un requerimiento completo: sus datos, su cierre, la conformidad del cliente, todos sus avances y todos sus riesgos. */
public record RequirementDetailResponse(
        Long id,
        String code,
        ProjectSummary project,
        String title,
        String description,
        Priority priority,
        RequirementStatus status,
        int progress,
        PersonSummary createdBy,
        Instant createdAt,
        Instant updatedAt,
        Instant closedAt,
        PersonSummary closedBy,
        String closureNote,
        /** true si el equipo ya lo cerró y falta la conformidad del cliente. */
        boolean awaitingApproval,
        Instant approvedAt,
        PersonSummary approvedBy,
        /** Conformidades y devoluciones del cliente, de la más reciente a la más antigua. */
        List<ReviewResponse> reviews,
        /** Imágenes y videos que adjuntó quien lo pidió (el "antes"). */
        List<EvidenceResponse> attachments,
        List<ProgressUpdateResponse> updates,
        List<RiskResponse> risks
) {
}
