package com.uai.hackaton_base.modules.users.application.dto;

import com.uai.hackaton_base.modules.users.domain.Role;
import com.uai.hackaton_base.shared.validation.Phone;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UserCreateRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 120, message = "El nombre no debe exceder 120 caracteres")
        String name,

        @NotBlank(message = "El email es obligatorio")
        @Email(message = "Formato de email inválido")
        @Size(max = 180, message = "El email no debe exceder 180 caracteres")
        String email,

        @NotBlank(message = "La contraseña es obligatoria")
        @Size(min = 6, max = 100, message = "La contraseña debe tener entre 6 y 100 caracteres")
        String password,

        @NotNull(message = "El rol es obligatorio")
        Role role,

        /** Número de WhatsApp con código de país. Opcional. */
        @Phone
        String phone
) {
}
