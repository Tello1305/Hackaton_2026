package com.uai.hackaton_base.modules.projects.application;

import com.uai.hackaton_base.modules.projects.domain.Project;
import com.uai.hackaton_base.modules.projects.infrastructure.ProjectRepository;
import com.uai.hackaton_base.modules.users.domain.Role;
import com.uai.hackaton_base.modules.users.domain.User;
import com.uai.hackaton_base.shared.exception.BadRequestException;
import com.uai.hackaton_base.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

/**
 * Decide qué proyectos puede ver cada persona. Es la única regla de acceso por proyecto del sistema:
 *  - La gerencia (ADMIN) ve todos los proyectos.
 *  - El equipo técnico y los clientes ven solo los proyectos de los que son miembros.
 * Los requerimientos, avances, riesgos y reportes heredan el acceso de su proyecto.
 */
@Service
@RequiredArgsConstructor
public class ProjectAccessService {

    private final ProjectRepository projectRepository;

    /** Ids de todos los proyectos que la persona puede ver. */
    @Transactional(readOnly = true)
    public Set<Long> visibleProjectIds(User user) {
        return new HashSet<>(user.getRole() == Role.ADMIN
                ? projectRepository.findAllIds()
                : projectRepository.findIdsByMember(user.getId()));
    }

    /**
     * Los proyectos sobre los que hay que consultar: el que se pidió (si la persona puede verlo)
     * o, si no se pidió ninguno, todos los que puede ver.
     */
    @Transactional(readOnly = true)
    public Set<Long> scope(User user, Long requestedProjectId) {
        Set<Long> visible = visibleProjectIds(user);
        if (requestedProjectId == null) {
            return visible;
        }
        if (!visible.contains(requestedProjectId)) {
            throw new AccessDeniedException("No tienes acceso a ese proyecto");
        }
        return Set.of(requestedProjectId);
    }

    /** Devuelve el proyecto si existe y la persona puede verlo. */
    @Transactional(readOnly = true)
    public Project requireVisible(Long projectId, User user) {
        if (projectId == null) {
            throw new BadRequestException("Elige un proyecto");
        }
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Proyecto", projectId));
        requireAccess(project, user);
        return project;
    }

    /** Corta con "acceso denegado" si la persona no puede ver ese proyecto. */
    public void requireAccess(Project project, User user) {
        if (user.getRole() == Role.ADMIN) {
            return;
        }
        if (project == null || !projectRepository.findIdsByMember(user.getId()).contains(project.getId())) {
            throw new AccessDeniedException("No tienes acceso a ese proyecto");
        }
    }
}
