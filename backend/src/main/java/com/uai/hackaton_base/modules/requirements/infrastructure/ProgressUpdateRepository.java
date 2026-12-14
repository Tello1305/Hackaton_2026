package com.uai.hackaton_base.modules.requirements.infrastructure;

import com.uai.hackaton_base.modules.requirements.domain.ProgressUpdate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProgressUpdateRepository extends JpaRepository<ProgressUpdate, Long> {

    /** Historial de un requerimiento, del avance más reciente al más antiguo. */
    @EntityGraph(attributePaths = {"author", "evidences"})
    List<ProgressUpdate> findByRequirementIdOrderByCreatedAtDescIdDesc(Long requirementId);

    /** Seguimiento: los avances de unos proyectos registrados entre dos instantes. */
    @EntityGraph(attributePaths = {"author", "requirement", "requirement.project"})
    Page<ProgressUpdate> findByRequirementProjectIdInAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            Collection<Long> projectIds, Instant start, Instant end, Pageable pageable);

    /** Lo mismo, solo de los requerimientos que registró una persona (lo que ve un cliente). */
    @EntityGraph(attributePaths = {"author", "requirement", "requirement.project"})
    Page<ProgressUpdate> findByRequirementProjectIdInAndRequirementCreatedByIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            Collection<Long> projectIds, Long createdById, Instant start, Instant end, Pageable pageable);

    /** Para los reportes: todos los avances de un proyecto en un periodo, en orden cronológico. */
    @EntityGraph(attributePaths = {"author", "requirement", "requirement.project"})
    List<ProgressUpdate> findByRequirementProjectIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtAscIdAsc(
            Long projectId, Instant start, Instant end);

    /** El último avance de un requerimiento anterior a un instante: dice en qué porcentaje estaba entonces. */
    Optional<ProgressUpdate> findFirstByRequirementIdAndCreatedAtLessThanOrderByCreatedAtDescIdDesc(Long requirementId, Instant before);

    /** Para exportar: avances de varios requerimientos dentro de un rango, en orden cronológico. */
    @EntityGraph(attributePaths = {"author", "requirement", "requirement.project"})
    List<ProgressUpdate> findByRequirementIdInAndCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtAscIdAsc(
            Collection<Long> requirementIds, Instant start, Instant end);
}
