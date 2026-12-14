package com.uai.hackaton_base.modules.requirements.infrastructure;

import com.uai.hackaton_base.modules.requirements.domain.Evidence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EvidenceRepository extends JpaRepository<Evidence, UUID> {

    /** Lo que se adjuntó directamente al requerimiento (no a un avance), en el orden en que se subió. */
    List<Evidence> findByRequirementIdOrderByCreatedAtAscFileNameAsc(Long requirementId);
}
