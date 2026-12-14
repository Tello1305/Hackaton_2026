package com.uai.hackaton_base.modules.ai.application.dto;

/** Estado del asistente, para que el frontend avise si falta configurarlo. */
public record AiStatus(String provider, String model, boolean configured, String hint) {
}
