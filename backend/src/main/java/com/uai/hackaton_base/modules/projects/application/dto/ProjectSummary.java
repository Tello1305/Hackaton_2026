package com.uai.hackaton_base.modules.projects.application.dto;

import com.uai.hackaton_base.modules.projects.domain.Project;

/** Lo mínimo de un proyecto para mostrar a cuál pertenece algo. */
public record ProjectSummary(Long id, String name, String client) {

    public static ProjectSummary from(Project project) {
        return project == null ? null : new ProjectSummary(project.getId(), project.getName(), project.getClient());
    }
}
