package com.uai.hackaton_base.modules.projects.domain;

import com.uai.hackaton_base.modules.users.domain.User;
import com.uai.hackaton_base.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Un proyecto: el sistema que se construye para un cliente (por ejemplo, BOSS para IBR).
 * Agrupa requerimientos y reportes, y tiene sus miembros: las personas del cliente y del equipo
 * que pueden verlo. La gerencia ve todos los proyectos sin necesidad de ser miembro.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "projects", indexes = @Index(name = "idx_projects_created_by", columnList = "created_by_id"))
public class Project extends BaseEntity {

    @Column(nullable = false, unique = true, length = 150)
    private String name;

    /** Para quién es el proyecto: el nombre de la empresa cliente. */
    @Column(length = 150)
    private String client;

    @Column(length = 1000)
    private String description;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProjectStatus status = ProjectStatus.ACTIVE;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_id", nullable = false)
    private User createdBy;

    /** Personas que pueden ver el proyecto (además de la gerencia, que ve todos). */
    @Builder.Default
    @ManyToMany
    @JoinTable(name = "project_members",
            joinColumns = @JoinColumn(name = "project_id"),
            inverseJoinColumns = @JoinColumn(name = "user_id"),
            // Para encontrar rápido los proyectos de una persona
            indexes = @Index(name = "idx_project_members_user", columnList = "user_id"))
    private Set<User> members = new LinkedHashSet<>();

    public boolean isArchived() {
        return status == ProjectStatus.ARCHIVED;
    }
}
