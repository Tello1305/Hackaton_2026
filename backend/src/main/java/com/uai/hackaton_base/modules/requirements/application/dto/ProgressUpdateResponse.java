package com.uai.hackaton_base.modules.requirements.application.dto;

import com.uai.hackaton_base.modules.requirements.domain.ProgressUpdate;
import com.uai.hackaton_base.modules.requirements.domain.Requirement;

import java.time.Instant;
import java.util.List;

/** Un avance con sus evidencias y el requerimiento al que pertenece. */
public record ProgressUpdateResponse(
        Long id,
        Long requirementId,
        String requirementCode,
        String requirementTitle,
        String description,
        int percent,
        PersonSummary author,
        Instant createdAt,
        List<EvidenceResponse> evidences
) {

    public static ProgressUpdateResponse from(ProgressUpdate update) {
        Requirement requirement = update.getRequirement();
        return new ProgressUpdateResponse(
                update.getId(),
                requirement.getId(),
                requirement.getCode(),
                requirement.getTitle(),
                update.getDescription(),
                update.getPercent(),
                PersonSummary.from(update.getAuthor()),
                update.getCreatedAt(),
                update.getEvidences().stream().map(EvidenceResponse::from).toList());
    }
}
