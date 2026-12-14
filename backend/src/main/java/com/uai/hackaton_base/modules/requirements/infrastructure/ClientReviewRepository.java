package com.uai.hackaton_base.modules.requirements.infrastructure;

import com.uai.hackaton_base.modules.requirements.domain.ClientReview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClientReviewRepository extends JpaRepository<ClientReview, Long> {

    /** Respuestas del cliente a un requerimiento, de la más reciente a la más antigua. */
    List<ClientReview> findByRequirementIdOrderByCreatedAtDescIdDesc(Long requirementId);
}
