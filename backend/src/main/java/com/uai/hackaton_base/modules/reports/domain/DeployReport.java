package com.uai.hackaton_base.modules.reports.domain;

import com.uai.hackaton_base.modules.projects.domain.Project;
import com.uai.hackaton_base.modules.users.domain.User;
import com.uai.hackaton_base.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
 * Un reporte de avance, normalmente generado después de un despliegue.
 * Guarda el periodo que cubre y su resumen. El detalle (avances, cierres, riesgos) no se copia aquí:
 * se vuelve a leer del historial, que nunca cambia, así que el reporte muestra siempre lo mismo.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "deploy_reports", indexes = {
        @Index(name = "idx_deploy_reports_project", columnList = "project_id, period_end"),
        @Index(name = "idx_deploy_reports_period_end", columnList = "period_end"),
        @Index(name = "idx_deploy_reports_created_by", columnList = "created_by_id")
})
public class DeployReport extends BaseEntity {

    /**
     * Proyecto del que trata el reporte. Todo reporte tiene uno: lo exige el backend al generarlo.
     * En la base la columna admite vacío solo para poder añadirla a una tabla que ya tenía datos.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id")
    private Project project;

    @Column(nullable = false, length = 150)
    private String name;

    /** Inicio del periodo (incluido). Vacío = desde el primer registro del sistema. */
    @Column(name = "period_start")
    private Instant periodStart;

    /** Fin del periodo (sin incluir). El siguiente reporte "desde el último" empieza exactamente aquí. */
    @Column(name = "period_end", nullable = false)
    private Instant periodEnd;

    /** Resumen para el cliente, en texto plano. */
    @Column(nullable = false, length = 6000)
    private String summary;

    /** true si el resumen lo redactó la IA; false si es el texto automático de respaldo. */
    @Column(name = "ai_generated", nullable = false)
    private boolean aiGenerated;

    // Cifras del periodo, para mostrarlas en la lista sin recalcular
    @Column(name = "updates_count", nullable = false)
    private int updatesCount;

    @Column(name = "requirements_count", nullable = false)
    private int requirementsCount;

    @Column(name = "closed_count", nullable = false)
    private int closedCount;

    @Column(name = "open_risks_count", nullable = false)
    private int openRisksCount;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_id", nullable = false)
    private User createdBy;
}
