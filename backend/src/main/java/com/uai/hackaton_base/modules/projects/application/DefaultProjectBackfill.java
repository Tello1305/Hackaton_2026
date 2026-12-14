package com.uai.hackaton_base.modules.projects.application;

import com.uai.hackaton_base.modules.projects.domain.Project;
import com.uai.hackaton_base.modules.projects.infrastructure.ProjectRepository;
import com.uai.hackaton_base.modules.users.infrastructure.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;

/**
 * Al arrancar, pone en un proyecto llamado "General" los requerimientos y reportes que se registraron
 * antes de que existieran los proyectos. Así nada queda suelto ni se pierde de vista.
 * Si no hay nada pendiente (lo normal), no hace nada.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultProjectBackfill implements CommandLineRunner {

    static final String DEFAULT_PROJECT = "General";

    private final JdbcTemplate jdbc;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public void run(String... args) {
        // Quién registró lo más antiguo que está sin proyecto: figurará como creador del proyecto "General"
        List<Long> owners = jdbc.queryForList("""
                select created_by_id from (
                    select created_by_id, created_at from requirements where project_id is null
                    union all
                    select created_by_id, created_at from deploy_reports where project_id is null
                ) sin_proyecto order by created_at limit 1
                """, Long.class);
        if (owners.isEmpty()) {
            return;
        }

        Project general = projectRepository.findByNameIgnoreCase(DEFAULT_PROJECT).orElseGet(() ->
                projectRepository.saveAndFlush(Project.builder()
                        .name(DEFAULT_PROJECT)
                        .description("Requerimientos registrados antes de que existieran los proyectos.")
                        .createdBy(userRepository.getReferenceById(owners.get(0)))
                        // Todos siguen viendo lo que ya veían
                        .members(new LinkedHashSet<>(userRepository.findAll()))
                        .build()));

        int requirements = jdbc.update("update requirements set project_id = ? where project_id is null", general.getId());
        int reports = jdbc.update("update deploy_reports set project_id = ? where project_id is null", general.getId());
        log.info("{} requerimientos y {} reportes sin proyecto se movieron al proyecto \"{}\"", requirements, reports, DEFAULT_PROJECT);
    }
}
