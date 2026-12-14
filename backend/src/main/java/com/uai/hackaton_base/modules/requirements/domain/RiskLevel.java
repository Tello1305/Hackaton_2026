package com.uai.hackaton_base.modules.requirements.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum RiskLevel {
    HIGH("Alto"),
    MEDIUM("Medio"),
    LOW("Bajo");

    private final String label;
}
