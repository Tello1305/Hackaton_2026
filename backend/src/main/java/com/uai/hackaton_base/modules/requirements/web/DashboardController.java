package com.uai.hackaton_base.modules.requirements.web;

import com.uai.hackaton_base.modules.requirements.application.DashboardService;
import com.uai.hackaton_base.modules.requirements.application.dto.DashboardResponse;
import com.uai.hackaton_base.modules.users.domain.User;
import com.uai.hackaton_base.shared.api.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Tablero de inicio: los indicadores de lo que la persona puede ver. */
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping
    public ResponseEntity<ApiResponse<DashboardResponse>> dashboard(@AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(ApiResponse.ok(dashboardService.dashboard(currentUser)));
    }
}
