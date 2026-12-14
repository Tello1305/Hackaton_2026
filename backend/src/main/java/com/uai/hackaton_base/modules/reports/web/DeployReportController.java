package com.uai.hackaton_base.modules.reports.web;

import com.uai.hackaton_base.modules.reports.application.DeployReportService;
import com.uai.hackaton_base.modules.reports.application.dto.ReportDetailResponse;
import com.uai.hackaton_base.modules.reports.application.dto.ReportPreviewResponse;
import com.uai.hackaton_base.modules.reports.application.dto.ReportRequest;
import com.uai.hackaton_base.modules.reports.application.dto.ReportSummaryResponse;
import com.uai.hackaton_base.modules.users.domain.User;
import com.uai.hackaton_base.shared.api.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.LocalDate;

/**
 * Rutas de los reportes de avance.
 * Cada reporte es de un proyecto, y solo lo ve quien puede ver ese proyecto.
 * Leerlos: cualquier usuario con acceso (el cliente los consulta). Generarlos y borrarlos: solo el equipo.
 */
@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class DeployReportController {

    private static final String TEAM_ONLY = "hasAnyRole('ADMIN','SUPERVISOR')";

    private final DeployReportService reportService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<ReportSummaryResponse>>> list(
            @RequestParam(required = false) Long projectId,
            @PageableDefault(size = 10) Pageable pageable,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok(reportService.list(pageable, projectId, currentUser)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ReportDetailResponse>> get(@PathVariable Long id, @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok(reportService.get(id, currentUser)));
    }

    /** Qué cubriría un reporte de ese proyecto generado ahora. Sin fechas: desde su último reporte. */
    @GetMapping("/preview")
    @PreAuthorize(TEAM_ONLY)
    public ResponseEntity<ApiResponse<ReportPreviewResponse>> preview(
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok(reportService.preview(projectId, from, to, currentUser)));
    }

    @PostMapping
    @PreAuthorize(TEAM_ONLY)
    public ResponseEntity<ApiResponse<ReportDetailResponse>> generate(
            @Valid @RequestBody(required = false) ReportRequest request,
            @AuthenticationPrincipal User currentUser) {
        ReportDetailResponse created = reportService.generate(
                request != null ? request : new ReportRequest(null, null, null, null), currentUser);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(ApiResponse.ok("Reporte generado", created));
    }

    /** Vuelve a redactar el resumen con la IA (por ejemplo, si al generarlo la IA no estaba disponible). */
    @PostMapping("/{id}/summary")
    @PreAuthorize(TEAM_ONLY)
    public ResponseEntity<ApiResponse<ReportDetailResponse>> rewriteSummary(
            @PathVariable Long id, @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok("Resumen redactado con IA", reportService.rewriteSummary(id, currentUser)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(TEAM_ONLY)
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id, @AuthenticationPrincipal User currentUser) {
        reportService.delete(id, currentUser);
        return ResponseEntity.ok(ApiResponse.ok("Reporte eliminado", null));
    }
}
