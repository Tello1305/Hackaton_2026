package com.uai.hackaton_base.modules.requirements.application.dto;

import com.uai.hackaton_base.modules.requirements.domain.Evidence;

import java.util.UUID;

/** Una evidencia lista para mostrarse. "url" es la ruta desde la que se descarga o reproduce. */
public record EvidenceResponse(UUID id, String fileName, String contentType, long size, boolean video, String url) {

    public static EvidenceResponse from(Evidence evidence) {
        return new EvidenceResponse(
                evidence.getId(),
                evidence.getFileName(),
                evidence.getContentType(),
                evidence.getSize(),
                evidence.isVideo(),
                "/api/files/" + evidence.getId());
    }
}
