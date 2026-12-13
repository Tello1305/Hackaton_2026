package com.uai.hackaton_base.modules.auth.web;

import com.uai.hackaton_base.modules.auth.application.AuthService;
import com.uai.hackaton_base.modules.auth.application.dto.AuthResponse;
import com.uai.hackaton_base.modules.auth.application.dto.ChangePasswordRequest;
import com.uai.hackaton_base.modules.auth.application.dto.LoginRequest;
import com.uai.hackaton_base.modules.auth.application.dto.RegisterRequest;
import com.uai.hackaton_base.modules.auth.application.dto.UpdateProfileRequest;
import com.uai.hackaton_base.modules.users.domain.User;
import com.uai.hackaton_base.shared.api.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Sesión y cuenta propia:
 *   POST /api/auth/register      público
 *   POST /api/auth/login         público
 *   GET  /api/auth/me            usuario del token
 *   PUT  /api/auth/me            editar mi nombre
 *   PUT  /api/auth/me/password   cambiar mi contraseña
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Cuenta creada", authService.register(request)));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Sesión iniciada", authService.login(request)));
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<AuthResponse.UserSummary>> me(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(ApiResponse.ok(AuthResponse.UserSummary.from(user)));
    }

    @PutMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<AuthResponse.UserSummary>> updateProfile(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Perfil actualizado", authService.updateProfile(user.getId(), request)));
    }

    @PutMapping("/me/password")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        authService.changePassword(user.getId(), request);
        return ResponseEntity.ok(ApiResponse.ok("Contraseña actualizada", null));
    }
}
