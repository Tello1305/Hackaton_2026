package com.uai.hackaton_base.modules.requirements.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * El contenido de una evidencia (los bytes de la imagen o del video). Comparte id con su Evidence.
 * Se guarda en la base de datos para que todo el equipo vea los mismos archivos sin configurar nada más.
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "evidence_contents")
public class EvidenceContent {

    @Id
    private UUID id;

    // "bytea" es el tipo de PostgreSQL para guardar archivos; H2 (pruebas) también lo entiende
    @Column(nullable = false, columnDefinition = "bytea")
    private byte[] data;
}
