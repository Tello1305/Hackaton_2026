package com.uai.hackaton_base.modules.requirements.infrastructure;

import com.uai.hackaton_base.modules.requirements.domain.Risk;
import com.uai.hackaton_base.modules.requirements.domain.RiskStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface RiskRepository extends JpaRepository<Risk, Long> {

    @EntityGraph(attributePaths = "createdBy")
    List<Risk> findByRequirementIdOrderByCreatedAtDescIdDesc(Long requirementId);

    @EntityGraph(attributePaths = {"createdBy", "requirement"})
    List<Risk> findByRequirementIdInOrderByCreatedAtAscIdAsc(Collection<Long> requirementIds);

    /**
     * Riesgos que seguían abiertos en un instante dado, de requerimientos que aún no estaban cerrados.
     * Sirve para reconstruir cómo estaban los riesgos al terminar un periodo.
     */
    @Query("""
            select r from Risk r join fetch r.requirement q join fetch r.createdBy
            where r.createdAt < :at
              and (r.mitigatedAt is null or r.mitigatedAt >= :at)
              and (q.closedAt is null or q.closedAt >= :at)
            order by r.createdAt asc, r.id asc
            """)
    List<Risk> findOpenAt(@Param("at") Instant at);

    long countByMitigatedAtGreaterThanEqualAndMitigatedAtLessThan(Instant start, Instant end);

    /** Cuántos riesgos en ese estado tiene cada requerimiento. Devuelve filas [idRequerimiento, cantidad]. */
    @Query("""
            select r.requirement.id, count(r) from Risk r
            where r.status = :status and r.requirement.id in :requirementIds
            group by r.requirement.id
            """)
    List<Object[]> countByStatusPerRequirement(@Param("status") RiskStatus status,
                                               @Param("requirementIds") Collection<Long> requirementIds);
}
