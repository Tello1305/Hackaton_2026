package com.uai.hackaton_base.modules.projects.application;

import com.uai.hackaton_base.modules.projects.application.dto.ProjectRequest;
import com.uai.hackaton_base.modules.projects.application.dto.ProjectResponse;
import com.uai.hackaton_base.modules.projects.domain.Project;
import com.uai.hackaton_base.modules.projects.domain.ProjectStatus;
import com.uai.hackaton_base.modules.projects.infrastructure.ProjectRepository;
import com.uai.hackaton_base.modules.users.application.UserDeletingEvent;
import com.uai.hackaton_base.modules.users.domain.User;
import com.uai.hackaton_base.modules.users.infrastructure.UserRepository;
import com.uai.hackaton_base.shared.exception.BadRequestException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Alta, edición y consulta de proyectos. Crearlos y editarlos es cosa de la gerencia. */
@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final ProjectAccessService access;

    /** Los proyectos que la persona puede ver, por orden alfabético. */
    @Transactional(readOnly = true)
    public List<ProjectResponse> list(User user) {
        Set<Long> ids = access.visibleProjectIds(user);
        if (ids.isEmpty()) {
            return List.of();
        }
        return projectRepository.findByIdInOrderByNameAsc(ids).stream().map(ProjectResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ProjectResponse get(Long id, User user) {
        return ProjectResponse.from(access.requireVisible(id, user));
    }

    @Transactional
    public ProjectResponse create(ProjectRequest request, User currentUser) {
        String name = request.name().trim();
        if (projectRepository.existsByNameIgnoreCase(name)) {
            throw new BadRequestException("Ya existe un proyecto con ese nombre");
        }
        Project project = Project.builder()
                .name(name)
                .client(clean(request.client()))
                .description(clean(request.description()))
                .status(Boolean.TRUE.equals(request.archived()) ? ProjectStatus.ARCHIVED : ProjectStatus.ACTIVE)
                .createdBy(userRepository.getReferenceById(currentUser.getId()))
                .members(membersOf(request.memberIds()))
                .build();
        return ProjectResponse.from(projectRepository.saveAndFlush(project));
    }

    @Transactional
    public ProjectResponse update(Long id, ProjectRequest request, User currentUser) {
        Project project = access.requireVisible(id, currentUser);
        String name = request.name().trim();
        if (projectRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new BadRequestException("Ya existe un proyecto con ese nombre");
        }
        project.setName(name);
        project.setClient(clean(request.client()));
        project.setDescription(clean(request.description()));
        if (request.archived() != null) {
            project.setStatus(request.archived() ? ProjectStatus.ARCHIVED : ProjectStatus.ACTIVE);
        }
        if (request.memberIds() != null) {
            project.setMembers(membersOf(request.memberIds()));
        }
        return ProjectResponse.from(projectRepository.saveAndFlush(project));
    }

    private Set<User> membersOf(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new LinkedHashSet<>();
        }
        List<User> users = userRepository.findAllById(ids);
        if (users.size() != ids.size()) {
            throw new BadRequestException("Alguna de las personas elegidas ya no existe");
        }
        return new LinkedHashSet<>(users);
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    /** Cuando se va a eliminar una cuenta, deja de ser miembro de sus proyectos (si no, la base de datos impide borrarla). */
    @EventListener
    @Transactional
    public void onUserDeleting(UserDeletingEvent event) {
        List<Long> projectIds = projectRepository.findIdsByMember(event.userId());
        projectRepository.findByIdInOrderByNameAsc(projectIds)
                .forEach(project -> project.getMembers().removeIf(member -> member.getId().equals(event.userId())));
    }
}
