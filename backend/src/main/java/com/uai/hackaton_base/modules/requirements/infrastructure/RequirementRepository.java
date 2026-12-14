package com.uai.hackaton_base.modules.requirements.infrastructure;

import java.util.Collection;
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
    @EntityGraph(attributePaths = {"createdBy", "project"})
    Page<Requirement> findAll(Specification<Requirement> spec, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"createdBy", "project"})
    List<Requirement> findAll(Specification<Requirement> spec, Sort sort);

    /** Todos los requerimientos de unos proyectos, para las vistas de conjunto. */
    @EntityGraph(attributePaths = "project")
    List<Requirement> findByProjectIdInOrderByIdAsc(Collection<Long> projectIds);

    /** Requerimientos de un proyecto cerrados dentro de un periodo. */
    @EntityGraph(attributePaths = "closedBy")
    List<Requirement> findByProjectIdAndClosedAtGreaterThanEqualAndClosedAtLessThanOrderByClosedAtAscIdAsc(Long projectId, Instant start, Instant end);

    /** Requerimientos de un proyecto registrados dentro de un periodo. */
    @EntityGraph(attributePaths = "createdBy")
    List<Requirement> findByProjectIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtAscIdAsc(Long projectId, Instant start, Instant end);
}
