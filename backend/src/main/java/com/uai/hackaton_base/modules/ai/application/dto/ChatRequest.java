package com.uai.hackaton_base.modules.ai.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Mensaje que la persona envía al asistente.
 * conversationId identifica la conversación para que el asistente recuerde lo anterior;
 * si llega vacío, se inicia una conversación nueva.
 */
public record ChatRequest(
        @NotBlank(message = "Escribe un mensaje")
        @Size(max = 4000, message = "El mensaje no debe exceder 4000 caracteres")
        String message,

        @Size(max = 80, message = "Identificador de conversación inválido")
        String conversationId
) {
}
