package com.uai.hackaton_base.modules.requirements.domain;

import com.uai.hackaton_base.modules.users.domain.User;
import com.uai.hackaton_base.shared.domain.BaseEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Un avance: qué se hizo en un requerimiento, en qué porcentaje quedó y sus evidencias.
 * Los avances no se editan: juntos son el historial del requerimiento. Solo la gerencia puede borrar uno
 * registrado por error.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
// Los índices aceleran las búsquedas por estas columnas (por requerimiento, por fecha, por persona)
@Table(name = "progress_updates", indexes = {
        @Index(name = "idx_progress_updates_requirement", columnList = "requirement_id, created_at"),
        @Index(name = "idx_progress_updates_created_at", columnList = "created_at"),
        @Index(name = "idx_progress_updates_author", columnList = "author_id")
})
public class ProgressUpdate extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requirement_id", nullable = false)
    private Requirement requirement;

    @Column(nullable = false, length = 2000)
    private String description;

    /** Porcentaje en que queda el requerimiento con este avance, de 0 a 100. */
    @Column(nullable = false)
    private int percent;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private User author;

    /**
     * Cuándo vio el cliente este avance por primera vez (al abrir su requerimiento o su inicio).
     * Con esto se mide cuánto tarda en enterarse. Vacío = todavía no lo ha visto.
     */
    @Column(name = "seen_by_client_at")
    private Instant seenByClientAt;

    @Builder.Default
    @OneToMany(mappedBy = "progressUpdate", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createdAt, fileName")
    private List<Evidence> evidences = new ArrayList<>();
}
