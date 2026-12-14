package com.uai.hackaton_base.modules.requirements.domain;

import com.uai.hackaton_base.modules.users.domain.User;
import com.uai.hackaton_base.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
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

/**
 * Un riesgo de un requerimiento: algo que puede retrasarlo o impedirlo.
 * Un riesgo resuelto se marca como mitigado y queda en el historial. Solo la gerencia puede borrar uno registrado por error.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
// Los índices aceleran las búsquedas por estas columnas (por requerimiento, por fecha, por persona)
@Table(name = "risks", indexes = {
        @Index(name = "idx_risks_requirement", columnList = "requirement_id"),
        @Index(name = "idx_risks_created_by", columnList = "created_by_id")
})
public class Risk extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requirement_id", nullable = false)
    private Requirement requirement;

    @Column(nullable = false, length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RiskLevel level;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RiskStatus status = RiskStatus.OPEN;

    /** Qué se hará (o se hizo) para que el riesgo no ocurra. */
    @Column(length = 1000)
    private String mitigation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_id", nullable = false)
    private User createdBy;

    @Column(name = "mitigated_at")
    private Instant mitigatedAt;
}
