package com.uai.hackaton_base.modules.requirements.application;

import com.uai.hackaton_base.modules.projects.application.ProjectAccessService;
import com.uai.hackaton_base.modules.requirements.application.dto.DashboardResponse;
import com.uai.hackaton_base.modules.requirements.application.dto.DashboardResponse.AttentionItem;
import com.uai.hackaton_base.modules.requirements.application.dto.DashboardResponse.AttentionType;
import com.uai.hackaton_base.modules.requirements.application.dto.DashboardResponse.DayActivity;
import com.uai.hackaton_base.modules.requirements.application.dto.DashboardResponse.PersonLoad;
import com.uai.hackaton_base.modules.requirements.domain.ClientReview;
import com.uai.hackaton_base.modules.requirements.domain.ProgressUpdate;
import com.uai.hackaton_base.modules.requirements.domain.Requirement;
import com.uai.hackaton_base.modules.requirements.domain.RequirementStatus;
import com.uai.hackaton_base.modules.requirements.domain.ReviewDecision;
import com.uai.hackaton_base.modules.requirements.domain.Risk;
import com.uai.hackaton_base.modules.requirements.domain.RiskLevel;
import com.uai.hackaton_base.modules.requirements.domain.RiskStatus;
import com.uai.hackaton_base.modules.requirements.infrastructure.ClientReviewRepository;
import com.uai.hackaton_base.modules.requirements.infrastructure.ProgressUpdateRepository;
import com.uai.hackaton_base.modules.requirements.infrastructure.RequirementRepository;
import com.uai.hackaton_base.modules.requirements.infrastructure.RiskRepository;
import com.uai.hackaton_base.modules.users.domain.User;
import com.uai.hackaton_base.shared.time.DateRanges;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Calcula el tablero: cómo va el conjunto de requerimientos que la persona puede ver y qué necesita atención.
 * Todo sale de los datos registrados; aquí no se guarda nada.
 */
@Service
@RequiredArgsConstructor
public class DashboardService {

    /** Días sin actividad a partir de los cuales un requerimiento abierto se considera parado. */
    private static final int STALE_AFTER_DAYS = RequirementInsightsService.STALE_AFTER_DAYS;
    /** Días que muestra el gráfico de actividad (incluido hoy). */
    private static final int ACTIVITY_DAYS = 35;
    /** Periodo sobre el que se cuentan el trabajo del equipo, las evidencias y el tiempo de aviso: el mismo del gráfico. */
    private static final int TEAM_DAYS = ACTIVITY_DAYS;
    private static final int MAX_ATTENTION = 10;
    private static final int MAX_TEAM = 8;

    private final RequirementRepository requirementRepository;
    private final ProgressUpdateRepository progressUpdateRepository;
    private final RiskRepository riskRepository;
    private final ClientReviewRepository reviewRepository;
    private final ProjectAccessService projectAccess;
    private final DateRanges dateRanges;

    @Transactional(readOnly = true)
    public DashboardResponse dashboard(User currentUser) {
        Instant now = Instant.now();
        Set<Long> projectIds = projectAccess.visibleProjectIds(currentUser);
        List<Requirement> requirements = projectIds.isEmpty() ? List.of()
                : requirementRepository.findByProjectIdInOrderByIdAsc(projectIds).stream()
                        .filter(requirement -> RequirementAccess.canSee(requirement, currentUser))
                        .toList();
        List<Long> ids = requirements.stream().map(Requirement::getId).toList();

        List<Requirement> open = requirements.stream().filter(requirement -> !requirement.isClosed()).toList();
        Set<Long> openIds = open.stream().map(Requirement::getId).collect(Collectors.toSet());

        // Riesgos sin resolver de requerimientos que siguen abiertos
        List<Risk> openRisks = ids.isEmpty() ? List.of()
                : riskRepository.findByRequirementIdInOrderByCreatedAtAscIdAsc(ids).stream()
                        .filter(risk -> risk.getStatus() == RiskStatus.OPEN && openIds.contains(risk.getRequirement().getId()))
                        .toList();
        List<Risk> highRisks = openRisks.stream().filter(risk -> risk.getLevel() == RiskLevel.HIGH).toList();

        // Respuestas del cliente; la última de cada requerimiento dice si está devuelto
        List<ClientReview> reviews = ids.isEmpty() ? List.of() : reviewRepository.findByRequirementIdInOrderByCreatedAtAscIdAsc(ids);
        Map<Long, ClientReview> lastReview = new HashMap<>();
        reviews.forEach(review -> lastReview.put(review.getRequirement().getId(), review));
        List<Requirement> returned = open.stream()
                .filter(requirement -> lastReview.containsKey(requirement.getId())
                        && lastReview.get(requirement.getId()).getDecision() == ReviewDecision.RETURNED)
                .toList();

        Instant staleBefore = now.minus(STALE_AFTER_DAYS, ChronoUnit.DAYS);
        List<Requirement> stale = open.stream()
                .filter(requirement -> requirement.getStatus() == RequirementStatus.IN_PROGRESS
                        && requirement.getUpdatedAt().isBefore(staleBefore))
                .toList();

        // Avances de las últimas cinco semanas: de ahí salen la actividad por día, el trabajo de cada persona,
        // la cobertura de evidencias y el tiempo que tarda el cliente en ver un avance
        LocalDate today = LocalDate.now(dateRanges.zone());
        Instant since = today.minusDays(TEAM_DAYS - 1L).atStartOfDay(dateRanges.zone()).toInstant();
        List<ProgressUpdate> updates = ids.isEmpty() ? List.of()
                : progressUpdateRepository.findByRequirementIdInAndCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtAscIdAsc(
                        ids, since, now.plusSeconds(60));

        return new DashboardResponse(
                requirements.size(),
                count(requirements, RequirementStatus.PENDING),
                count(requirements, RequirementStatus.IN_PROGRESS),
                requirements.stream().filter(Requirement::isAwaitingApproval).count(),
                requirements.stream().filter(requirement -> requirement.getApprovedAt() != null).count(),
                (int) Math.round(open.stream().mapToInt(Requirement::getProgress).average().orElse(0)),
                openRisks.size(),
                highRisks.size(),
                stale.size(),
                STALE_AFTER_DAYS,
                returned.size(),
                averageDays(requirements.stream()
                        .filter(requirement -> requirement.isClosed() && requirement.getClosedAt() != null)
                        .map(requirement -> Duration.between(requirement.getCreatedAt(), requirement.getClosedAt())).toList()),
                averageDays(requirements.stream()
                        .filter(requirement -> requirement.getApprovedAt() != null && requirement.getClosedAt() != null)
                        .map(requirement -> Duration.between(requirement.getClosedAt(), requirement.getApprovedAt())).toList()),
                reviews.isEmpty() ? null : (int) Math.round(100.0
                        * reviews.stream().filter(review -> review.getDecision() == ReviewDecision.RETURNED).count() / reviews.size()),
                averageMinutes(updates.stream()
                        .filter(update -> update.getSeenByClientAt() != null)
                        .map(update -> Duration.between(update.getCreatedAt(), update.getSeenByClientAt())).toList()),
                updates.stream().filter(update -> update.getSeenByClientAt() != null).count(),
                updates.isEmpty() ? null : (int) Math.round(100.0
                        * updates.stream().filter(update -> !update.getEvidences().isEmpty()).count() / updates.size()),
                countBetween(updates, now.minus(7, ChronoUnit.DAYS), now.plusSeconds(60)),
                countBetween(updates, now.minus(14, ChronoUnit.DAYS), now.minus(7, ChronoUnit.DAYS)),
                activity(updates, today),
                RequirementAccess.isTeam(currentUser) ? team(updates) : List.of(),
                attention(requirements, returned, lastReview, highRisks, stale));
    }

    /** Un punto por día, también los días sin avances: así el gráfico no tiene huecos. */
    private List<DayActivity> activity(List<ProgressUpdate> updates, LocalDate today) {
        Map<LocalDate, Long> perDay = updates.stream().collect(Collectors.groupingBy(
                update -> update.getCreatedAt().atZone(dateRanges.zone()).toLocalDate(), Collectors.counting()));
        List<DayActivity> days = new ArrayList<>();
        for (int daysAgo = ACTIVITY_DAYS - 1; daysAgo >= 0; daysAgo--) {
            LocalDate day = today.minusDays(daysAgo);
            days.add(new DayActivity(day, perDay.getOrDefault(day, 0L)));
        }
        return days;
    }

    /** Cuántos avances registró cada persona y en cuántos requerimientos distintos. */
    private static List<PersonLoad> team(List<ProgressUpdate> updates) {
        Map<String, List<ProgressUpdate>> byAuthor = updates.stream()
                .collect(Collectors.groupingBy(update -> update.getAuthor().getName(), LinkedHashMap::new, Collectors.toList()));
        return byAuthor.entrySet().stream()
                .map(entry -> new PersonLoad(entry.getKey(), entry.getValue().size(),
                        entry.getValue().stream().map(update -> update.getRequirement().getId()).distinct().count()))
                // Por nombre, no de más a menos: es para ver la carga de cada uno, no para compararlos
                .sorted(Comparator.comparing(PersonLoad::name))
                .limit(MAX_TEAM)
                .toList();
    }

    /**
     * Lo que necesita atención, por urgencia: devueltos por el cliente, con un riesgo alto, esperando conformidad,
     * parados y sin empezar. Cada requerimiento sale una sola vez, por el primer motivo que le toque.
     */
    private static List<AttentionItem> attention(List<Requirement> requirements, List<Requirement> returned,
                                                 Map<Long, ClientReview> lastReview, List<Risk> highRisks, List<Requirement> stale) {
        List<AttentionItem> items = new ArrayList<>();
        Set<Long> listed = new HashSet<>();

        returned.stream()
                .sorted(Comparator.comparing(requirement -> lastReview.get(requirement.getId()).getCreatedAt()))
                .forEach(requirement -> add(items, listed, AttentionType.RETURNED, requirement,
                        lastReview.get(requirement.getId()).getComment(), lastReview.get(requirement.getId()).getCreatedAt()));
        highRisks.forEach(risk -> add(items, listed, AttentionType.HIGH_RISK, risk.getRequirement(), risk.getDescription(), risk.getCreatedAt()));
        requirements.stream()
                .filter(Requirement::isAwaitingApproval)
                .sorted(Comparator.comparing(Requirement::getClosedAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .forEach(requirement -> add(items, listed, AttentionType.AWAITING_APPROVAL, requirement, null, requirement.getClosedAt()));
        stale.stream()
                .sorted(Comparator.comparing(Requirement::getUpdatedAt))
                .forEach(requirement -> add(items, listed, AttentionType.STALE, requirement, null, requirement.getUpdatedAt()));
        requirements.stream()
                .filter(requirement -> requirement.getStatus() == RequirementStatus.PENDING)
                .sorted(Comparator.comparing(Requirement::getCreatedAt))
                .forEach(requirement -> add(items, listed, AttentionType.NOT_STARTED, requirement, null, requirement.getCreatedAt()));

        return items.stream().limit(MAX_ATTENTION).toList();
    }

    private static void add(List<AttentionItem> items, Set<Long> listed, AttentionType type, Requirement requirement,
                            String detail, Instant since) {
        if (listed.add(requirement.getId())) {
            items.add(new AttentionItem(type, requirement.getId(), requirement.getCode(), requirement.getTitle(),
                    requirement.getPriority(), requirement.getProgress(), detail, since));
        }
    }

    /** Promedio en días, con un decimal. Vacío si no hay nada que promediar. */
    private static Double averageDays(List<Duration> durations) {
        if (durations.isEmpty()) {
            return null;
        }
        double days = durations.stream().mapToLong(Duration::toMinutes).average().orElse(0) / (60.0 * 24);
        return Math.round(days * 10) / 10.0;
    }

    /** Promedio en minutos, con un decimal. Vacío si no hay nada que promediar. */
    private static Double averageMinutes(List<Duration> durations) {
        if (durations.isEmpty()) {
            return null;
        }
        double minutes = durations.stream().mapToLong(duration -> Math.max(0, duration.toSeconds())).average().orElse(0) / 60.0;
        return Math.round(minutes * 10) / 10.0;
    }

    private static long countBetween(List<ProgressUpdate> updates, Instant from, Instant to) {
        return updates.stream().filter(update -> !update.getCreatedAt().isBefore(from) && update.getCreatedAt().isBefore(to)).count();
    }

    private static long count(List<Requirement> requirements, RequirementStatus status) {
        return requirements.stream().filter(requirement -> requirement.getStatus() == status).count();
    }
}
