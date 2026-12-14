package com.uai.hackaton_base.modules.reports.application;

import com.uai.hackaton_base.modules.projects.domain.Project;
import com.uai.hackaton_base.modules.projects.application.dto.ProjectSummary;
import com.uai.hackaton_base.modules.reports.application.dto.ClosedRequirement;
import com.uai.hackaton_base.modules.reports.application.dto.NewRequirement;
import com.uai.hackaton_base.modules.reports.application.dto.OpenRisk;
import com.uai.hackaton_base.modules.reports.application.dto.ReportStats;
import com.uai.hackaton_base.modules.reports.application.dto.RequirementProgress;
import com.uai.hackaton_base.modules.users.application.dto.PersonSummary;
import com.uai.hackaton_base.modules.requirements.application.dto.ProgressUpdateResponse;
import com.uai.hackaton_base.modules.requirements.domain.ProgressUpdate;
import com.uai.hackaton_base.modules.requirements.domain.Requirement;
import com.uai.hackaton_base.modules.requirements.infrastructure.ProgressUpdateRepository;
import com.uai.hackaton_base.modules.requirements.infrastructure.RequirementRepository;
import com.uai.hackaton_base.modules.requirements.infrastructure.RiskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reúne lo que pasó en un proyecto entre dos instantes: avances por requerimiento, cierres, requerimientos nuevos
 * y riesgos que seguían abiertos al final. Solo lee datos que ya no cambian (el historial).
 */
@Service
@RequiredArgsConstructor
public class ReportFactsService {

    private static final Instant BEGINNING = Instant.parse("1970-01-01T00:00:00Z");

    private final ProgressUpdateRepository progressUpdateRepository;
    private final RequirementRepository requirementRepository;
    private final RiskRepository riskRepository;

    /** @param periodStart inicio del periodo, o null para empezar desde el primer registro del proyecto */
    @Transactional(readOnly = true)
    public ReportFacts collect(Project project, Instant periodStart, Instant periodEnd) {
        Instant start = periodStart != null ? periodStart : BEGINNING;
        Long projectId = project.getId();

        // Avances del periodo, agrupados por requerimiento
        Map<Long, List<ProgressUpdate>> byRequirement = new LinkedHashMap<>();
        List<ProgressUpdate> updates = progressUpdateRepository
                .findByRequirementProjectIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtAscIdAsc(projectId, start, periodEnd);
        for (ProgressUpdate update : updates) {
            byRequirement.computeIfAbsent(update.getRequirement().getId(), id -> new ArrayList<>()).add(update);
        }

        List<RequirementProgress> progress = new ArrayList<>();
        for (List<ProgressUpdate> ownUpdates : byRequirement.values()) {
            Requirement requirement = ownUpdates.get(0).getRequirement();
            // En qué porcentaje estaba justo antes de empezar el periodo
            int percentBefore = progressUpdateRepository
                    .findFirstByRequirementIdAndCreatedAtLessThanOrderByCreatedAtDescIdDesc(requirement.getId(), start)
                    .map(ProgressUpdate::getPercent)
                    .orElse(0);
            int percentAfter = ownUpdates.get(ownUpdates.size() - 1).getPercent();
            progress.add(new RequirementProgress(
                    requirement.getId(),
                    requirement.getCode(),
                    requirement.getTitle(),
                    requirement.getPriority(),
                    percentBefore,
                    percentAfter,
                    ownUpdates.stream().map(ProgressUpdateResponse::from).toList()));
        }

        List<ClosedRequirement> closed = requirementRepository
                .findByProjectIdAndClosedAtGreaterThanEqualAndClosedAtLessThanOrderByClosedAtAscIdAsc(projectId, start, periodEnd).stream()
                .map(requirement -> new ClosedRequirement(
                        requirement.getId(),
                        requirement.getCode(),
                        requirement.getTitle(),
                        requirement.getProgress(),
                        requirement.getClosedAt(),
                        PersonSummary.from(requirement.getClosedBy()),
                        requirement.getClosureNote()))
                .toList();

        List<NewRequirement> created = requirementRepository
                .findByProjectIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtAscIdAsc(projectId, start, periodEnd).stream()
                .map(requirement -> new NewRequirement(
                        requirement.getId(),
                        requirement.getCode(),
                        requirement.getTitle(),
                        requirement.getPriority(),
                        PersonSummary.from(requirement.getCreatedBy()),
                        requirement.getCreatedAt()))
                .toList();

        List<OpenRisk> openRisks = riskRepository.findOpenAt(List.of(projectId), periodEnd).stream()
                .map(risk -> new OpenRisk(
                        risk.getRequirement().getId(),
                        risk.getRequirement().getCode(),
                        risk.getRequirement().getTitle(),
                        risk.getDescription(),
                        risk.getLevel(),
                        risk.getMitigation(),
                        risk.getCreatedAt()))
                .toList();

        long mitigated = riskRepository.countByRequirementProjectIdAndMitigatedAtGreaterThanEqualAndMitigatedAtLessThan(projectId, start, periodEnd);

        ReportStats stats = new ReportStats(
                updates.size(), progress.size(), closed.size(), created.size(), openRisks.size(), mitigated);
        return new ReportFacts(ProjectSummary.from(project), periodStart, periodEnd, stats, progress, closed, created, openRisks);
    }
}
