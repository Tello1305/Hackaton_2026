package com.uai.hackaton_base.modules.reports.application.dto;

import com.uai.hackaton_base.modules.requirements.application.dto.PersonSummary;

import java.time.Instant;

public record ClosedRequirement(
        Long requirementId,
        String code,
        String title,
        int progress,
        Instant closedAt,
        PersonSummary closedBy,
        String closureNote
) {
}
