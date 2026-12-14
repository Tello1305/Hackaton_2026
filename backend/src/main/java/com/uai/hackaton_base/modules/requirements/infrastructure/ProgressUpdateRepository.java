package com.uai.hackaton_base.modules.requirements.infrastructure;

import com.uai.hackaton_base.modules.requirements.domain.ProgressUpdate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface ProgressUpdateRepository extends JpaRepository<ProgressUpdate, Long> {

    /** Historial de un requerimiento, del avance más reciente al más antiguo. */
    @EntityGraph(attributePaths = {"author", "evidences"})
    List<ProgressUpdate> findByRequirementIdOrderByCreatedAtDescIdDesc(Long requirementId);

    /** Seguimiento general: todos los avances registrados entre dos instantes. */
    @EntityGraph(attributePaths = {"author", "requirement"})
    Page<ProgressUpdate> findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant start, Instant end, Pageable pageable);

    /** Para exportar: avances de varios requerimientos dentro de un rango, en orden cronológico. */
    @EntityGraph(attributePaths = {"author", "requirement"})
    List<ProgressUpdate> findByRequirementIdInAndCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtAscIdAsc(
            Collection<Long> requirementIds, Instant start, Instant end);
}
