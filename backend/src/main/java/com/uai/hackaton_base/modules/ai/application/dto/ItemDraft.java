package com.uai.hackaton_base.modules.ai.application.dto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

/**
 * Borrador de Item que la IA rellena leyendo una foto o un PDF.
 * EJEMPLO de extracción de datos: para otra entidad, crea un record parecido
 * y descríbele a la IA cada campo con @JsonPropertyDescription.
 */
public record ItemDraft(
        @JsonPropertyDescription("Nombre corto del elemento que aparece en el documento, máximo 150 caracteres")
        String name,

        @JsonPropertyDescription("Resumen de los datos relevantes del documento, máximo 500 caracteres")
        String description
) {
}
