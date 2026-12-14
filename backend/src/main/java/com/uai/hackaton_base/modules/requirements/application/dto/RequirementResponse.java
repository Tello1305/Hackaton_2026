package com.uai.hackaton_base.modules.requirements.application.dto;

import com.uai.hackaton_base.modules.projects.application.dto.ProjectSummary;
import com.uai.hackaton_base.modules.users.application.dto.PersonSummary;
import com.uai.hackaton_base.modules.requirements.domain.Priority;
import com.uai.hackaton_base.modules.requirements.domain.Requirement;
import com.uai.hackaton_base.modules.requirements.domain.RequirementStatus;

import java.time.Instant;

/** Un requerimiento tal como se ve en la lista. */
public record RequirementResponse(
        Long id,
        String code,
        ProjectSummary project,
        String title,
        String description,
        Priority priority,
        RequirementStatus status,
        int progress,
        long openRisks,
        PersonSummary createdBy,
        Instant createdAt,
        Instant updatedAt,
        Instant closedAt,
        /** true si el equipo ya lo cerró y falta la conformidad del cliente. */
        boolean awaitingApproval,
        Instant approvedAt
) {

    public static RequirementResponse from(Requirement requirement, long openRisks) {
        return new RequirementResponse(
                requirement.getId(),
                requirement.getCode(),
                ProjectSummary.from(requirement.getProject()),
                requirement.getTitle(),
                requirement.getDescription(),
                requirement.getPriority(),
                requirement.getStatus(),
                requirement.getProgress(),
                openRisks,
                PersonSummary.from(requirement.getCreatedBy()),
                requirement.getCreatedAt(),
                requirement.getUpdatedAt(),
                requirement.getClosedAt(),
                requirement.isAwaitingApproval(),
                requirement.getApprovedAt());
    }
}
