package com.uai.hackaton_base.modules.requirements.application;

import com.uai.hackaton_base.modules.requirements.application.dto.OpenRiskResponse;
import com.uai.hackaton_base.modules.requirements.application.dto.ProjectOverview;
import com.uai.hackaton_base.modules.requirements.application.dto.RequirementResponse;
import com.uai.hackaton_base.modules.requirements.application.dto.RiskResponse;
import com.uai.hackaton_base.modules.requirements.domain.Requirement;
import com.uai.hackaton_base.modules.requirements.domain.RequirementStatus;
import com.uai.hackaton_base.modules.requirements.infrastructure.RequirementRepository;
import com.uai.hackaton_base.modules.requirements.infrastructure.RiskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

/**
 * Vista de conjunto de los requerimientos: cuántos hay en cada estado, qué riesgos siguen abiertos
 * y cuáles llevan días sin moverse. La usa el asistente para responder "¿cómo va el proyecto?".
 */
@Service
@RequiredArgsConstructor
public class RequirementInsightsService {

    /** Días sin actividad a partir de los cuales un requerimiento abierto merece atención. */
    public static final int STALE_AFTER_DAYS = 7;

    private final RequirementRepository requirementRepository;
    private final RiskRepository riskRepository;
    private final RequirementService requirementService;

    @Transactional(readOnly = true)
    public ProjectOverview overview() {
        List<Requirement> all = requirementRepository.findAll(Sort.by("id"));
        List<Requirement> open = all.stream().filter(requirement -> !requirement.isClosed()).toList();
        Map<Long, Long> openRisks = requirementService.openRisksOf(open);
        Instant staleBefore = Instant.now().minus(STALE_AFTER_DAYS, ChronoUnit.DAYS);

        return new ProjectOverview(
                all.size(),
                count(all, RequirementStatus.PENDING),
                count(all, RequirementStatus.IN_PROGRESS),
                count(all, RequirementStatus.CLOSED),
                (int) Math.round(open.stream().mapToInt(Requirement::getProgress).average().orElse(0)),
                openRisks.values().stream().mapToLong(Long::longValue).sum(),
                open.stream()
                        .filter(requirement -> requirement.getUpdatedAt().isBefore(staleBefore))
                        .map(requirement -> RequirementResponse.from(requirement, openRisks.getOrDefault(requirement.getId(), 0L)))
                        .toList(),
                STALE_AFTER_DAYS,
                all.stream().map(Requirement::getUpdatedAt).max(Instant::compareTo).orElse(null));
    }

    /** Riesgos sin resolver de requerimientos que siguen abiertos, del más antiguo al más reciente. */
    @Transactional(readOnly = true)
    public List<OpenRiskResponse> openRisks() {
        return riskRepository.findOpenAt(Instant.now()).stream()
                .map(risk -> new OpenRiskResponse(
                        risk.getRequirement().getCode(), risk.getRequirement().getTitle(), RiskResponse.from(risk)))
                .toList();
    }

    private static long count(List<Requirement> requirements, RequirementStatus status) {
        return requirements.stream().filter(requirement -> requirement.getStatus() == status).count();
    }
}
