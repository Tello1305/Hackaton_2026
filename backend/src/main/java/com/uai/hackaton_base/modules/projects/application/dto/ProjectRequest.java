package com.uai.hackaton_base.modules.projects.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Set;

/** Datos para crear o editar un proyecto. */
public record ProjectRequest(
        @NotBlank(message = "Escribe el nombre del proyecto")
        @Size(max = 150, message = "El nombre admite hasta 150 caracteres")
        String name,

        @Size(max = 150, message = "El cliente admite hasta 150 caracteres")
        String client,

        @Size(max = 1000, message = "La descripción admite hasta 1000 caracteres")
        String description,

        /** Ids de las personas que pueden ver el proyecto. La gerencia lo ve siempre. */
        Set<Long> memberIds,

        /** true para archivarlo: se sigue viendo, pero ya no admite requerimientos nuevos. */
        Boolean archived
) {
}
