package com.uai.hackaton_base.modules.requirements.application.dto;

import com.uai.hackaton_base.modules.users.application.dto.PersonSummary;
import com.uai.hackaton_base.modules.requirements.domain.Risk;
import com.uai.hackaton_base.modules.requirements.domain.RiskLevel;
import com.uai.hackaton_base.modules.requirements.domain.RiskStatus;

import java.time.Instant;

public record RiskResponse(
        Long id,
        Long requirementId,
        String description,
        RiskLevel level,
        RiskStatus status,
        String mitigation,
        PersonSummary createdBy,
        Instant createdAt,
        Instant mitigatedAt
) {

    public static RiskResponse from(Risk risk) {
        return new RiskResponse(
                risk.getId(),
                risk.getRequirement().getId(),
                risk.getDescription(),
                risk.getLevel(),
                risk.getStatus(),
                risk.getMitigation(),
                PersonSummary.from(risk.getCreatedBy()),
                risk.getCreatedAt(),
                risk.getMitigatedAt());
    }
}
