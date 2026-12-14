package com.uai.hackaton_base.modules.users.application.dto;

import com.uai.hackaton_base.modules.users.domain.Role;
import com.uai.hackaton_base.shared.validation.Phone;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UserUpdateRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 120, message = "El nombre no debe exceder 120 caracteres")
        String name,

        @NotBlank(message = "El email es obligatorio")
        @Email(message = "Formato de email inválido")
        @Size(max = 180, message = "El email no debe exceder 180 caracteres")
        String email,

        @NotNull(message = "El rol es obligatorio")
        Role role,

        @NotNull(message = "Indica si la cuenta está activa")
        Boolean active,

        /** Número de WhatsApp con código de país. Vacío quita el número. */
        @Phone
        String phone
) {
}
