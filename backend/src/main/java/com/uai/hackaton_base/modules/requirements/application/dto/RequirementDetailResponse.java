package com.uai.hackaton_base.modules.requirements.application.dto;

import com.uai.hackaton_base.modules.requirements.domain.Priority;
import com.uai.hackaton_base.modules.requirements.domain.RequirementStatus;

import java.time.Instant;
import java.util.List;

/** Un requerimiento completo: sus datos, su cierre, todos sus avances y todos sus riesgos. */
public record RequirementDetailResponse(
        Long id,
        String code,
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
        List<ProgressUpdateResponse> updates,
        List<RiskResponse> risks
) {
}
