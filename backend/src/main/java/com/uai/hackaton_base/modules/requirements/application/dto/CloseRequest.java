package com.uai.hackaton_base.modules.requirements.application.dto;

import jakarta.validation.constraints.Size;

/** Nota opcional con la que se cierra un requerimiento. */
public record CloseRequest(
        @Size(max = 1000, message = "La nota de cierre admite hasta 1000 caracteres")
        String note
) {
}
