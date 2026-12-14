package com.uai.hackaton_base.modules.requirements.application.dto;

import com.uai.hackaton_base.modules.requirements.domain.Evidence;

import java.util.UUID;

/**
 * Una evidencia lista para mostrarse. "url" es la ruta desde la que se descarga o reproduce;
 * si "external" es true, es un enlace a otro sitio y no un archivo guardado aquí.
 */
public record EvidenceResponse(UUID id, String fileName, String contentType, long size, boolean video, boolean external, String url) {

    public static EvidenceResponse from(Evidence evidence) {
        return new EvidenceResponse(
                evidence.getId(),
                evidence.getFileName(),
                evidence.getContentType(),
                evidence.getSize(),
                evidence.isVideo(),
                evidence.isExternal(),
                evidence.isExternal() ? evidence.getExternalUrl() : "/api/files/" + evidence.getId());
    }
}
