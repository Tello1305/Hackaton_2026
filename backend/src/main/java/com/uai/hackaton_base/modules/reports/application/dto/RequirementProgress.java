package com.uai.hackaton_base.modules.reports.application.dto;

import com.uai.hackaton_base.modules.requirements.application.dto.ProgressUpdateResponse;
import com.uai.hackaton_base.modules.requirements.domain.Priority;

import java.util.List;

/** Lo que avanzó un requerimiento en el periodo: de qué porcentaje a cuál, y con qué avances. */
public record RequirementProgress(
        Long requirementId,
        String code,
        String title,
        Priority priority,
        int percentBefore,
        int percentAfter,
        List<ProgressUpdateResponse> updates
) {
}
