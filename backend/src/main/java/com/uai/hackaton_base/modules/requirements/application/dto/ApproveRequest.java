package com.uai.hackaton_base.modules.requirements.application.dto;

import jakarta.validation.constraints.Size;

/** Comentario opcional con el que el cliente da su conformidad. */
public record ApproveRequest(
        @Size(max = 1000, message = "El comentario admite hasta 1000 caracteres")
        String comment
) {
}
