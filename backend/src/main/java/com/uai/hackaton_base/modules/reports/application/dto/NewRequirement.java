package com.uai.hackaton_base.modules.reports.application.dto;

import com.uai.hackaton_base.modules.requirements.application.dto.PersonSummary;
import com.uai.hackaton_base.modules.requirements.domain.Priority;

import java.time.Instant;

public record NewRequirement(
        Long requirementId,
        String code,
        String title,
        Priority priority,
        PersonSummary createdBy,
        Instant createdAt
) {
}
