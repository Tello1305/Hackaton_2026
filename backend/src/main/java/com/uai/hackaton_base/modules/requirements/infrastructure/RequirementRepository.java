package com.uai.hackaton_base.modules.requirements.infrastructure;

import com.uai.hackaton_base.modules.requirements.domain.Requirement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.Instant;
import java.util.List;

public interface RequirementRepository extends JpaRepository<Requirement, Long>, JpaSpecificationExecutor<Requirement> {

    // Trae también a quien lo registró, para no ir a buscarlo fila por fila
    @Override
    @EntityGraph(attributePaths = "createdBy")
    Page<Requirement> findAll(Specification<Requirement> spec, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = "createdBy")
    List<Requirement> findAll(Specification<Requirement> spec, Sort sort);

    /** Requerimientos cerrados dentro de un periodo. */
    @EntityGraph(attributePaths = "closedBy")
    List<Requirement> findByClosedAtGreaterThanEqualAndClosedAtLessThanOrderByClosedAtAscIdAsc(Instant start, Instant end);

    /** Requerimientos registrados dentro de un periodo. */
    @EntityGraph(attributePaths = "createdBy")
    List<Requirement> findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtAscIdAsc(Instant start, Instant end);
}
