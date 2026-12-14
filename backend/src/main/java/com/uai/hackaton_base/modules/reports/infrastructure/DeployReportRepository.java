package com.uai.hackaton_base.modules.reports.infrastructure;

import com.uai.hackaton_base.modules.reports.domain.DeployReport;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.Optional;

public interface DeployReportRepository extends JpaRepository<DeployReport, Long> {

    /** El reporte de un proyecto que llega más lejos en el tiempo: el siguiente "desde el último" continúa donde este terminó. */
    Optional<DeployReport> findFirstByProjectIdOrderByPeriodEndDescIdDesc(Long projectId);

    /** Reportes de unos proyectos, del más reciente al más antiguo. */
    @EntityGraph(attributePaths = {"createdBy", "project"})
    Page<DeployReport> findByProjectIdInOrderByCreatedAtDescIdDesc(Collection<Long> projectIds, Pageable pageable);
}
