package com.uai.hackaton_base.modules.requirements.application.dto;

import com.uai.hackaton_base.modules.requirements.domain.Priority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Datos para registrar o editar un requerimiento. */
public record RequirementRequest(
        /** Proyecto al que pertenece. Obligatorio al registrar; al editar no se cambia. */
        Long projectId,

        @NotBlank(message = "Escribe un título")
        @Size(max = 150, message = "El título admite hasta 150 caracteres")
        String title,

        @Size(max = 4000, message = "La descripción admite hasta 4000 caracteres")
        String description,

        @NotNull(message = "Elige una prioridad")
        Priority priority
) {
}
