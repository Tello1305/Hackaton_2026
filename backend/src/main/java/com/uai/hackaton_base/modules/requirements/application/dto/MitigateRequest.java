package com.uai.hackaton_base.modules.requirements.application.dto;

import jakarta.validation.constraints.Size;

/** Qué se hizo para resolver un riesgo. Si viene vacío se conserva el plan que ya tenía. */
public record MitigateRequest(
        @Size(max = 1000, message = "El texto admite hasta 1000 caracteres")
        String mitigation
) {
}
