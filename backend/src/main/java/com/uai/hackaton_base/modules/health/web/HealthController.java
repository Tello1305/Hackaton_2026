package com.uai.hackaton_base.modules.health.web;

import com.uai.hackaton_base.shared.api.ApiResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final Environment environment;
    private final boolean securityEnabled;

    public HealthController(
            Environment environment,
            @Value("${app.security.enabled:true}") boolean securityEnabled
    ) {
        this.environment = environment;
        this.securityEnabled = securityEnabled;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> health() {
        String[] activeProfiles = environment.getActiveProfiles();
        Map<String, Object> info = Map.of(
                "status", "UP",
                "application", environment.getProperty("spring.application.name", "hackaton-base"),
                "profiles", activeProfiles.length == 0 ? new String[]{"default"} : activeProfiles,
                "securityEnabled", securityEnabled
        );
        return ResponseEntity.ok(ApiResponse.ok("Backend operativo", info));
    }
}
