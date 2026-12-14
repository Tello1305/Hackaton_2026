package com.uai.hackaton_base.modules.projects.application;

import com.uai.hackaton_base.modules.projects.domain.Project;
import com.uai.hackaton_base.modules.projects.infrastructure.ProjectRepository;
import com.uai.hackaton_base.modules.users.application.UserCreatedEvent;
import com.uai.hackaton_base.modules.users.domain.Role;
import com.uai.hackaton_base.modules.users.domain.User;
import com.uai.hackaton_base.modules.users.infrastructure.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * El proyecto por defecto: BOSS, el sistema que hoy se construye para IBR.
 *
 * Mientras el sistema se use para un solo proyecto, esta clase hace que nadie tenga que pensar en proyectos:
 *  - Al arrancar, si todavía no hay ningún proyecto, crea el proyecto por defecto.
 *  - Lo que se registró antes de que existieran los proyectos pasa a él.
 *  - Cada cuenta nueva entra sola como miembro (app.projects.auto-join-default).
 *
 * El día que haya varios proyectos, basta con poner app.projects.auto-join-default=false
 * y elegir los miembros de cada proyecto desde la pantalla Proyectos. No hay que tocar código.
 */
@Slf4j
@Component
@Order(100) // después de crear el administrador inicial
@RequiredArgsConstructor
public class DefaultProjectService implements CommandLineRunner {

    private final JdbcTemplate jdbc;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;

    @Value("${app.projects.default-name:BOSS}")
    private String defaultName;

    @Value("${app.projects.default-client:IBR}")
    private String defaultClient;

    @Value("${app.projects.auto-join-default:true}")
    private boolean autoJoin;

    @Override
    @Transactional
    public void run(String... args) {
        if (projectRepository.count() == 0) {
            create();
        }
        adoptOrphans();
    }

    /** Cuando se crea una cuenta, entra sola en el proyecto por defecto (si esa opción está activa). */
    @EventListener
    @Transactional
    public void onUserCreated(UserCreatedEvent event) {
        if (!autoJoin) {
            return;
        }
        User user = userRepository.findById(event.userId()).orElse(null);
        // La gerencia ve todos los proyectos: no necesita ser miembro
        if (user == null || user.getRole() == Role.ADMIN) {
            return;
        }
        projectRepository.findByNameIgnoreCase(defaultName).ifPresent(project -> project.getMembers().add(user));
    }

    /** Pone en el proyecto por defecto los requerimientos y reportes que no tienen proyecto. */
    void adoptOrphans() {
        Long orphans = jdbc.queryForObject("""
                select (select count(*) from requirements where project_id is null)
                     + (select count(*) from deploy_reports where project_id is null)
                """, Long.class);
        if (orphans == null || orphans == 0) {
            return;
        }
        Optional<Project> target = projectRepository.findByNameIgnoreCase(defaultName).or(this::create);
        if (target.isEmpty()) {
            return;
        }
        Long projectId = target.get().getId();
        int requirements = jdbc.update("update requirements set project_id = ? where project_id is null", projectId);
        int reports = jdbc.update("update deploy_reports set project_id = ? where project_id is null", projectId);
        log.info("{} requerimientos y {} reportes sin proyecto pasaron al proyecto \"{}\"", requirements, reports, defaultName);
    }

    /** Crea el proyecto por defecto con las cuentas que ya existen como miembros. Necesita que haya algún usuario. */
    private Optional<Project> create() {
        List<User> users = userRepository.findAll();
        Optional<User> creator = users.stream().filter(user -> user.getRole() == Role.ADMIN).findFirst()
                .or(() -> users.stream().findFirst());
        if (creator.isEmpty()) {
            return Optional.empty();
        }
        Project project = projectRepository.saveAndFlush(Project.builder()
                .name(defaultName)
                .client(defaultClient.isBlank() ? null : defaultClient)
                .createdBy(creator.get())
                .members(users.stream().filter(user -> user.getRole() != Role.ADMIN)
                        .collect(Collectors.toCollection(LinkedHashSet::new)))
                .build());
        log.info("Proyecto por defecto \"{}\" creado", defaultName);
        return Optional.of(project);
    }
}
