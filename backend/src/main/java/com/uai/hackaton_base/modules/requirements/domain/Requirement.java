package com.uai.hackaton_base.modules.requirements.domain;

import com.uai.hackaton_base.modules.projects.domain.Project;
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
 * Un requerimiento del cliente: lo que pide, su prioridad y cómo va.
 * De él cuelgan sus avances (ProgressUpdate, con evidencias), sus riesgos (Risk) y las respuestas del cliente
 * a cada entrega (ClientReview).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
// Los índices aceleran las búsquedas por estas columnas (por requerimiento, por fecha, por persona)
@Table(name = "requirements", indexes = {
        @Index(name = "idx_requirements_project", columnList = "project_id"),
        @Index(name = "idx_requirements_created_at", columnList = "created_at"),
        @Index(name = "idx_requirements_closed_at", columnList = "closed_at"),
        @Index(name = "idx_requirements_created_by", columnList = "created_by_id"),
        @Index(name = "idx_requirements_closed_by", columnList = "closed_by_id"),
        @Index(name = "idx_requirements_approved_by", columnList = "approved_by_id")
})
public class Requirement extends BaseEntity {

    /**
     * Proyecto al que pertenece. Todo requerimiento tiene uno: lo exige el backend al registrarlo.
     * En la base la columna admite vacío solo para poder añadirla a una tabla que ya tenía datos.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id")
    private Project project;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(length = 4000)
    private String description;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Priority priority = Priority.MEDIUM;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RequirementStatus status = RequirementStatus.PENDING;

    /** Porcentaje de avance, de 0 a 100. Siempre es el del último avance registrado. */
    @Column(nullable = false)
    private int progress;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_id", nullable = false)
    private User createdBy;

    // ----- Cierre: lo registra el equipo al terminar. Si el cliente devuelve el requerimiento, se vacía -----

    @Column(name = "closed_at")
    private Instant closedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "closed_by_id")
    private User closedBy;

    @Column(name = "closure_note", length = 1000)
    private String closureNote;

    // ----- Conformidad del cliente: se rellena cuando aprueba la entrega, y ya no cambia -----

    @Column(name = "approved_at")
    private Instant approvedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approved_by_id")
    private User approvedBy;

    /** Código con el que todos nombran el requerimiento: REQ-001, REQ-002... */
    public String getCode() {
        return codeOf(getId());
    }

    public static String codeOf(Long id) {
        return "REQ-%03d".formatted(id);
    }

    public boolean isClosed() {
        return status == RequirementStatus.CLOSED;
    }

    /** El equipo ya lo cerró y el cliente todavía no ha dado su conformidad ni lo ha devuelto. */
    public boolean isAwaitingApproval() {
        return isClosed() && approvedAt == null;
    }
}
