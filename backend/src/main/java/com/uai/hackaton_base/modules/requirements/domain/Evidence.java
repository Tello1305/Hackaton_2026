package com.uai.hackaton_base.modules.requirements.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * Una imagen o un video. Pertenece a un avance (la evidencia de lo hecho) o directamente al requerimiento
 * (lo que adjunta quien lo pide, el "antes"): lleva uno de los dos, nunca ambos.
 * Aquí van solo los datos del archivo; su contenido está en EvidenceContent, para no cargarlo al listar.
 * Si es un enlace a algo que ya está en internet (externalUrl), no se guarda ningún archivo.
 * El id es aleatorio e imposible de adivinar: es lo que protege el enlace del archivo.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "evidences", indexes = {
        @Index(name = "idx_evidences_progress_update", columnList = "progress_update_id"),
        @Index(name = "idx_evidences_requirement", columnList = "requirement_id")})
public class Evidence {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /** El avance al que pertenece. Vacío si es un adjunto del requerimiento. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "progress_update_id")
    private ProgressUpdate progressUpdate;

    /** El requerimiento al que se adjuntó directamente. Vacío si es la evidencia de un avance. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requirement_id")
    private Requirement requirement;

    /** Dirección de la imagen o video cuando es un enlace y no un archivo subido. */
    @Column(name = "external_url", length = 1000)
    private String externalUrl;

    @Column(name = "file_name", nullable = false)
    private String fileName;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    /** Tamaño en bytes. */
    @Column(nullable = false)
    private long size;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public boolean isExternal() {
        return externalUrl != null;
    }

    public boolean isVideo() {
        return contentType.startsWith("video/");
    }
}
