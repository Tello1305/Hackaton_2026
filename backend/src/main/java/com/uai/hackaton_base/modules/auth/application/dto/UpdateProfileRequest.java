package com.uai.hackaton_base.modules.auth.application.dto;

import com.uai.hackaton_base.shared.validation.Phone;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** El usuario edita sus propios datos desde "Mi perfil". */
public record UpdateProfileRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 120, message = "El nombre no debe exceder 120 caracteres")
        String name,

        /** Número de WhatsApp con código de país. Vacío quita el número. */
        @Phone
        String phone
) {
}
