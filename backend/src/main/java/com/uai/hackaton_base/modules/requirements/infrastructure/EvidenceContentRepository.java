package com.uai.hackaton_base.modules.requirements.infrastructure;

import com.uai.hackaton_base.modules.requirements.domain.EvidenceContent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface EvidenceContentRepository extends JpaRepository<EvidenceContent, UUID> {
}
