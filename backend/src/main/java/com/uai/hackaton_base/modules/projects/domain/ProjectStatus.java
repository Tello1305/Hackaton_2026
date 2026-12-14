package com.uai.hackaton_base.modules.projects.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Un proyecto archivado se sigue pudiendo consultar, pero ya no admite requerimientos nuevos. */
@Getter
@RequiredArgsConstructor
public enum ProjectStatus {
    ACTIVE("Activo"),
    ARCHIVED("Archivado");

    private final String label;
}
