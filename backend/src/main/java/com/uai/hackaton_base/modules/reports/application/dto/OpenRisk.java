package com.uai.hackaton_base.modules.reports.application.dto;

import com.uai.hackaton_base.modules.requirements.domain.RiskLevel;

import java.time.Instant;

/** Un riesgo que seguía abierto al terminar el periodo. */
public record OpenRisk(
        Long requirementId,
        String code,
        String title,
        String description,
        RiskLevel level,
        String mitigation,
        Instant createdAt
) {
}
