package com.uai.hackaton_base.modules.requirements.application;

import com.uai.hackaton_base.modules.projects.application.ProjectAccessService;
import com.uai.hackaton_base.modules.projects.application.dto.ProjectSummary;
import com.uai.hackaton_base.modules.projects.domain.Project;
import com.uai.hackaton_base.modules.requirements.application.dto.OpenRiskResponse;
import com.uai.hackaton_base.modules.requirements.application.dto.ProjectOverview;
import com.uai.hackaton_base.modules.requirements.application.dto.RequirementResponse;
import com.uai.hackaton_base.modules.requirements.application.dto.RiskResponse;
import com.uai.hackaton_base.modules.requirements.domain.Requirement;
import com.uai.hackaton_base.modules.requirements.domain.RequirementStatus;
import com.uai.hackaton_base.modules.requirements.infrastructure.RequirementRepository;
import com.uai.hackaton_base.modules.requirements.infrastructure.RiskRepository;
import com.uai.hackaton_base.modules.users.domain.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Vista de conjunto de los requerimientos: cuántos hay en cada estado, qué riesgos siguen abiertos
 * y cuáles llevan días sin moverse. Siempre dentro de los proyectos que la persona puede ver.
 * La usan la pantalla de proyectos y el asistente ("¿cómo va el proyecto?").
 */
@Service
@RequiredArgsConstructor
public class RequirementInsightsService {

    /** Días sin actividad a partir de los cuales un requerimiento abierto merece atención. */
    public static final int STALE_AFTER_DAYS = 7;

    private final RequirementRepository requirementRepository;
    private final RiskRepository riskRepository;
    private final RequirementService requirementService;
    private final ProjectAccessService projectAccess;

    /** Las cifras de un proyecto o, si no se indica ninguno, de todos los que la persona puede ver, sumados. */
    @Transactional(readOnly = true)
    public ProjectOverview overview(User currentUser, Long projectId) {
        Set<Long> projectIds = projectAccess.scope(currentUser, projectId);
        List<Requirement> requirements = projectIds.isEmpty() ? List.of() : visibleIn(projectIds, currentUser);
        ProjectSummary project = projectId == null || requirements.isEmpty() ? null
                : ProjectSummary.from(requirements.get(0).getProject());
        return summarize(project, requirements);
    }

    /** Las cifras de cada proyecto que la persona puede ver, por separado. Solo los que tienen requerimientos. */
    @Transactional(readOnly = true)
    public List<ProjectOverview> overviewByProject(User currentUser) {
        Set<Long> projectIds = projectAccess.visibleProjectIds(currentUser);
        if (projectIds.isEmpty()) {
            return List.of();
        }
        Map<Long, List<Requirement>> byProject = new LinkedHashMap<>();
        for (Requirement requirement : visibleIn(projectIds, currentUser)) {
            byProject.computeIfAbsent(requirement.getProject().getId(), id -> new ArrayList<>()).add(requirement);
        }
        return byProject.values().stream()
                .map(requirements -> summarize(ProjectSummary.from(requirements.get(0).getProject()), requirements))
                .toList();
    }

    /** Riesgos sin resolver de requerimientos que siguen abiertos, del más antiguo al más reciente. */
    @Transactional(readOnly = true)
    public List<OpenRiskResponse> openRisks(User currentUser, Long projectId) {
        Set<Long> projectIds = projectAccess.scope(currentUser, projectId);
        if (projectIds.isEmpty()) {
            return List.of();
        }
        return riskRepository.findOpenAt(projectIds, Instant.now()).stream()
                .filter(risk -> RequirementAccess.canSee(risk.getRequirement(), currentUser))
                .map(risk -> {
                    Project project = risk.getRequirement().getProject();
                    return new OpenRiskResponse(risk.getRequirement().getCode(), risk.getRequirement().getTitle(),
                            project == null ? null : project.getName(), RiskResponse.from(risk));
                })
                .toList();
    }

    /** Los requerimientos de esos proyectos que la persona puede ver: el equipo, todos; un cliente, los suyos. */
    private List<Requirement> visibleIn(Set<Long> projectIds, User currentUser) {
        return requirementRepository.findByProjectIdInOrderByIdAsc(projectIds).stream()
                .filter(requirement -> RequirementAccess.canSee(requirement, currentUser))
                .toList();
    }

    private ProjectOverview summarize(ProjectSummary project, List<Requirement> all) {
        List<Requirement> open = all.stream().filter(requirement -> !requirement.isClosed()).toList();
        Map<Long, Long> openRisks = requirementService.openRisksOf(open);
        Instant staleBefore = Instant.now().minus(STALE_AFTER_DAYS, ChronoUnit.DAYS);
        return new ProjectOverview(
                project,
                all.size(),
                count(all, RequirementStatus.PENDING),
                count(all, RequirementStatus.IN_PROGRESS),
                count(all, RequirementStatus.CLOSED),
                all.stream().filter(Requirement::isAwaitingApproval).count(),
                (int) Math.round(open.stream().mapToInt(Requirement::getProgress).average().orElse(0)),
                openRisks.values().stream().mapToLong(Long::longValue).sum(),
                open.stream()
                        .filter(requirement -> requirement.getUpdatedAt().isBefore(staleBefore))
                        .map(requirement -> RequirementResponse.from(requirement, openRisks.getOrDefault(requirement.getId(), 0L)))
                        .toList(),
                STALE_AFTER_DAYS,
                all.stream().map(Requirement::getUpdatedAt).max(Instant::compareTo).orElse(null));
    }

    private static long count(List<Requirement> requirements, RequirementStatus status) {
        return requirements.stream().filter(requirement -> requirement.getStatus() == status).count();
    }
}
