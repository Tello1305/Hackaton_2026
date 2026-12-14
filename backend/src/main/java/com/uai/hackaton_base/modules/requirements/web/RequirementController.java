package com.uai.hackaton_base.modules.requirements.web;

import org.springframework.web.bind.annotation.DeleteMapping;
import com.uai.hackaton_base.modules.requirements.application.dto.ProjectOverview;
import com.uai.hackaton_base.modules.requirements.application.RequirementInsightsService;
import com.uai.hackaton_base.modules.requirements.application.RequirementExportService;
import com.uai.hackaton_base.modules.requirements.application.RequirementService;
import com.uai.hackaton_base.modules.requirements.application.dto.ApproveRequest;
import com.uai.hackaton_base.modules.requirements.application.dto.CloseRequest;
import com.uai.hackaton_base.modules.requirements.application.dto.ReturnRequest;
import com.uai.hackaton_base.modules.requirements.application.dto.MitigateRequest;
import com.uai.hackaton_base.modules.requirements.application.dto.ProgressUpdateResponse;
import com.uai.hackaton_base.modules.requirements.application.dto.RequirementDetailResponse;
import com.uai.hackaton_base.modules.requirements.application.dto.RequirementFilter;
import com.uai.hackaton_base.modules.requirements.application.dto.RequirementRequest;
import com.uai.hackaton_base.modules.requirements.application.dto.RequirementResponse;
import com.uai.hackaton_base.modules.requirements.application.dto.RiskRequest;
import com.uai.hackaton_base.modules.requirements.application.dto.RiskResponse;
import com.uai.hackaton_base.modules.requirements.domain.Priority;
import com.uai.hackaton_base.modules.requirements.domain.RequirementStatus;
import com.uai.hackaton_base.modules.users.domain.User;
import com.uai.hackaton_base.shared.api.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

/**
 * Rutas de requerimientos, avances y riesgos.
 * Todo ocurre dentro de los proyectos que la persona puede ver (la gerencia ve todos; el resto, donde es miembro).
 * Ver, exportar y registrar un requerimiento: cualquier usuario con acceso al proyecto.
 * Registrar avances y riesgos, y cerrar: solo el equipo (roles ADMIN y SUPERVISOR). Borrar: solo la gerencia.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class RequirementController {

    private static final String TEAM_ONLY = "hasAnyRole('ADMIN','SUPERVISOR')";

    /** La conformidad es del cliente; la gerencia puede registrarla en su nombre. El equipo técnico, no. */

    private static final String CLIENT_OR_MANAGEMENT = "hasAnyRole('USER', 'ADMIN')";
    private static final MediaType XLSX = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final RequirementService requirementService;
    private final RequirementInsightsService insightsService;
    private final RequirementExportService exportService;

    // ---------------------------------------------------------------- Consultas

    @GetMapping("/requirements")
    public ResponseEntity<ApiResponse<Page<RequirementResponse>>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) RequirementStatus status,
            @RequestParam(required = false) Priority priority,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) Boolean awaitingApproval,
            @PageableDefault(size = 10, sort = "updatedAt", direction = Sort.Direction.DESC) Pageable pageable,
            @AuthenticationPrincipal User currentUser) {
        RequirementFilter filter = new RequirementFilter(search, status, priority, from, to, projectId, awaitingApproval);
        return ResponseEntity.ok(ApiResponse.ok(requirementService.list(filter, pageable, currentUser)));
    }

    @GetMapping("/requirements/{id}")
    public ResponseEntity<ApiResponse<RequirementDetailResponse>> get(
            @PathVariable Long id, @AuthenticationPrincipal User currentUser) {
        RequirementDetailResponse detail = requirementService.get(id, currentUser);
        // Si quien lo abre es el cliente, sus avances quedan anotados como vistos (para medir cuánto tarda en enterarse)
        requirementService.markSeenByClient(id, currentUser);
        return ResponseEntity.ok(ApiResponse.ok(detail));
    }

    /** Cómo va un proyecto (o todos los que la persona ve, sumados): totales por estado, avance y riesgos. */
    @GetMapping("/requirements/overview")
    public ResponseEntity<ApiResponse<ProjectOverview>> overview(
            @RequestParam(required = false) Long projectId, @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok(insightsService.overview(currentUser, projectId)));
    }

    /** Lo mismo, pero una fila por cada proyecto que la persona puede ver. */
    @GetMapping("/requirements/overview/projects")
    public ResponseEntity<ApiResponse<List<ProjectOverview>>> overviewByProject(@AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok(insightsService.overviewByProject(currentUser)));
    }

    /** Seguimiento: avances de todos los requerimientos entre dos fechas. */
    @GetMapping("/progress")
    public ResponseEntity<ApiResponse<Page<ProgressUpdateResponse>>> feed(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long projectId,
            @PageableDefault(size = 20) Pageable pageable,
            @AuthenticationPrincipal User currentUser) {
        Page<ProgressUpdateResponse> updates = requirementService.feed(from, to, projectId, pageable, currentUser);
        requirementService.markSeenByClient(updates.getContent().stream().map(ProgressUpdateResponse::id).toList(), currentUser);
        return ResponseEntity.ok(ApiResponse.ok(updates));
    }

    /** Descarga el Excel con los mismos filtros que la lista. */
    @GetMapping("/requirements/export")
    public ResponseEntity<byte[]> export(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) RequirementStatus status,
            @RequestParam(required = false) Priority priority,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) Boolean awaitingApproval,
            @AuthenticationPrincipal User currentUser) {
        RequirementFilter filter = new RequirementFilter(search, status, priority, from, to, projectId, awaitingApproval);
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        byte[] workbook = exportService.export(filter, baseUrl, currentUser);
        return ResponseEntity.ok()
                .contentType(XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("requerimientos-" + LocalDate.now() + ".xlsx").build().toString())
                .body(workbook);
    }

    // ---------------------------------------------------------------- Requerimientos

    @PostMapping("/requirements")
    public ResponseEntity<ApiResponse<RequirementDetailResponse>> create(
            @Valid @RequestBody RequirementRequest request,
            @AuthenticationPrincipal User currentUser) {
        RequirementDetailResponse created = requirementService.create(request, currentUser);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(ApiResponse.ok("Requerimiento registrado", created));
    }

    /** Adjunta imágenes o videos al pedido (el "antes"). Quien lo registró o el equipo, mientras siga abierto. */
    @PostMapping(value = "/requirements/{id}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<RequirementDetailResponse>> addAttachments(
            @PathVariable Long id,
            @RequestParam(required = false) List<MultipartFile> files,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok("Adjuntos guardados",
                requirementService.addAttachments(id, files, currentUser)));
    }

    @PutMapping("/requirements/{id}")
    public ResponseEntity<ApiResponse<RequirementDetailResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody RequirementRequest request,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok("Requerimiento actualizado",
                requirementService.update(id, request, currentUser)));
    }

    @PostMapping("/requirements/{id}/close")
    @PreAuthorize(TEAM_ONLY)
    public ResponseEntity<ApiResponse<RequirementDetailResponse>> close(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) CloseRequest request,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok("Requerimiento cerrado",
                requirementService.close(id, request, currentUser)));
    }

    /** El cliente (o la gerencia en su nombre) da su conformidad a un requerimiento cerrado. */
    @PostMapping("/requirements/{id}/approve")
    @PreAuthorize(CLIENT_OR_MANAGEMENT)
    public ResponseEntity<ApiResponse<RequirementDetailResponse>> approve(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) ApproveRequest request,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok("Conformidad registrada",
                requirementService.approve(id, request, currentUser)));
    }

    /** El cliente (o la gerencia en su nombre) devuelve un requerimiento cerrado, con el motivo. Vuelve a estar en progreso. */
    @PostMapping("/requirements/{id}/return")
    @PreAuthorize(CLIENT_OR_MANAGEMENT)
    public ResponseEntity<ApiResponse<RequirementDetailResponse>> returnToTeam(
            @PathVariable Long id,
            @Valid @RequestBody ReturnRequest request,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok("Requerimiento devuelto al equipo",
                requirementService.returnToTeam(id, request, currentUser)));
    }

    /** Borra un requerimiento con sus avances, evidencias y riesgos. Solo la gerencia; no se puede deshacer. */
    @DeleteMapping("/requirements/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id, @AuthenticationPrincipal User currentUser) {
        requirementService.delete(id, currentUser);
        return ResponseEntity.ok(ApiResponse.ok("Requerimiento eliminado", null));
    }

    // ---------------------------------------------------------------- Avances

    /** Registra un avance. Se envía como formulario (multipart) porque puede llevar imágenes y videos. */
    @PostMapping(value = "/requirements/{id}/progress", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(TEAM_ONLY)
    public ResponseEntity<ApiResponse<RequirementDetailResponse>> addProgress(
            @PathVariable Long id,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) Integer percent,
            @RequestParam(required = false) List<MultipartFile> files,
            @RequestParam(required = false) List<String> links,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok("Avance registrado",
                requirementService.addProgress(id, description, percent, files, links, currentUser)));
    }

    /** Borra un avance con sus evidencias. Solo la gerencia; el requerimiento vuelve al porcentaje del avance anterior. */
    @DeleteMapping("/progress/{updateId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<RequirementDetailResponse>> deleteProgress(
            @PathVariable Long updateId, @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok("Avance eliminado", requirementService.deleteProgress(updateId, currentUser)));
    }

    // ---------------------------------------------------------------- Riesgos

    @PostMapping("/requirements/{id}/risks")
    @PreAuthorize(TEAM_ONLY)
    public ResponseEntity<ApiResponse<RequirementDetailResponse>> addRisk(
            @PathVariable Long id,
            @Valid @RequestBody RiskRequest request,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok("Riesgo registrado",
                requirementService.addRisk(id, request, currentUser)));
    }

    @PutMapping("/risks/{riskId}/mitigate")
    @PreAuthorize(TEAM_ONLY)
    public ResponseEntity<ApiResponse<RiskResponse>> mitigateRisk(
            @PathVariable Long riskId,
            @Valid @RequestBody(required = false) MitigateRequest request,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok("Riesgo mitigado", requirementService.mitigateRisk(riskId, request, currentUser)));
    }

    /** Borra un riesgo. Solo la gerencia. */
    @DeleteMapping("/risks/{riskId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<RequirementDetailResponse>> deleteRisk(
            @PathVariable Long riskId, @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok("Riesgo eliminado", requirementService.deleteRisk(riskId, currentUser)));
    }
}
