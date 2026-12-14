package com.uai.hackaton_base.modules.projects.application.dto;

import com.uai.hackaton_base.modules.projects.domain.Project;
import com.uai.hackaton_base.modules.projects.domain.ProjectStatus;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

public record ProjectResponse(
        Long id,
        String name,
        String client,
        String description,
        ProjectStatus status,
        List<ProjectMember> members,
        Instant createdAt
) {

    public static ProjectResponse from(Project project) {
        return new ProjectResponse(
                project.getId(),
                project.getName(),
                project.getClient(),
                project.getDescription(),
                project.getStatus(),
                project.getMembers().stream().map(ProjectMember::from)
                        .sorted(Comparator.comparing(ProjectMember::name, String.CASE_INSENSITIVE_ORDER)).toList(),
                project.getCreatedAt());
    }
}
