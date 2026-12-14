package com.uai.hackaton_base.modules.requirements.web;

import com.uai.hackaton_base.modules.requirements.application.EvidenceFile;
import com.uai.hackaton_base.modules.requirements.application.RequirementService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;

/**
 * Entrega las imágenes y videos de evidencia.
 * Esta ruta no pide token porque el navegador no lo envía al cargar una imagen o un video.
 * La protege el id del archivo: es aleatorio y solo lo conoce quien ya puede ver el avance.
 */
@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class EvidenceFileController {

    private final RequirementService requirementService;

    @GetMapping("/{id}")
    public ResponseEntity<Resource> get(@PathVariable UUID id) {
        EvidenceFile file = requirementService.loadEvidence(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                        .filename(file.fileName(), StandardCharsets.UTF_8).build().toString())
                // El archivo de un id nunca cambia: el navegador puede guardarlo
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePrivate())
                // El navegador debe tratarlo solo como la imagen o el video que dice ser
                .header("X-Content-Type-Options", "nosniff")
                .header("Content-Security-Policy", "default-src 'none'; media-src 'self'; img-src 'self'; style-src 'unsafe-inline'")
                .body(new ByteArrayResource(file.data()));
    }
}
