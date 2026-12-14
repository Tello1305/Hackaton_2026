package com.uai.hackaton_base.modules.items.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ItemRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 150, message = "El nombre no debe exceder 150 caracteres")
        String name,

        @Size(max = 500, message = "La descripción no debe exceder 500 caracteres")
        String description,

        @Size(max = 40, message = "El estado no debe exceder 40 caracteres")
        String status
) {
}
