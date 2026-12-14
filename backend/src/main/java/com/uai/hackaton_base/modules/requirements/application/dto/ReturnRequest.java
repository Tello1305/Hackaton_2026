package com.uai.hackaton_base.modules.requirements.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Motivo por el que el cliente devuelve un requerimiento terminado. Es obligatorio: el equipo necesita saber qué corregir. */
public record ReturnRequest(
        @NotBlank(message = "Explica qué falta o qué hay que corregir")
        @Size(max = 1000, message = "El motivo admite hasta 1000 caracteres")
        String reason
) {
}
