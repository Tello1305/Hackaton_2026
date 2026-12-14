package com.uai.hackaton_base.modules.requirements.application.dto;

import com.uai.hackaton_base.modules.requirements.domain.RiskLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Datos para registrar un riesgo. */
public record RiskRequest(
        @NotBlank(message = "Describe el riesgo")
        @Size(max = 1000, message = "La descripción admite hasta 1000 caracteres")
        String description,

        @NotNull(message = "Elige un nivel")
        RiskLevel level,

        @Size(max = 1000, message = "El plan de mitigación admite hasta 1000 caracteres")
        String mitigation
) {
}
