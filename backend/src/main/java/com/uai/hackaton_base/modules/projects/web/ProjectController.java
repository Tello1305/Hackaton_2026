package com.uai.hackaton_base.modules.projects.web;

import com.uai.hackaton_base.modules.projects.application.ProjectService;
import com.uai.hackaton_base.modules.projects.application.dto.ProjectRequest;
import com.uai.hackaton_base.modules.projects.application.dto.ProjectResponse;
import com.uai.hackaton_base.modules.users.domain.User;
import com.uai.hackaton_base.shared.api.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * Rutas de proyectos. Cada persona ve solo sus proyectos; la gerencia (ADMIN) ve todos
 * y es la única que los crea, los edita, los archiva y decide quiénes son sus miembros.
 */
@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<ProjectResponse>>> list(@AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok(projectService.list(currentUser)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ProjectResponse>> get(@PathVariable Long id, @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok(projectService.get(id, currentUser)));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ProjectResponse>> create(
            @Valid @RequestBody ProjectRequest request, @AuthenticationPrincipal User currentUser) {
        ProjectResponse created = projectService.create(request, currentUser);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(ApiResponse.ok("Proyecto creado", created));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ProjectResponse>> update(
            @PathVariable Long id, @Valid @RequestBody ProjectRequest request, @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok("Proyecto actualizado", projectService.update(id, request, currentUser)));
    }
}
