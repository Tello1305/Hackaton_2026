package com.uai.hackaton_base.modules.requirements.infrastructure;

import com.uai.hackaton_base.modules.requirements.domain.Risk;
import com.uai.hackaton_base.modules.requirements.domain.RiskStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface RiskRepository extends JpaRepository<Risk, Long> {

    @EntityGraph(attributePaths = "createdBy")
    List<Risk> findByRequirementIdOrderByCreatedAtDescIdDesc(Long requirementId);

    @EntityGraph(attributePaths = {"createdBy", "requirement"})
    List<Risk> findByRequirementIdInOrderByCreatedAtAscIdAsc(Collection<Long> requirementIds);

    /** Cuántos riesgos en ese estado tiene cada requerimiento. Devuelve filas [idRequerimiento, cantidad]. */
    @Query("""
            select r.requirement.id, count(r) from Risk r
            where r.status = :status and r.requirement.id in :requirementIds
            group by r.requirement.id
            """)
    List<Object[]> countByStatusPerRequirement(@Param("status") RiskStatus status,
                                               @Param("requirementIds") Collection<Long> requirementIds);
}
