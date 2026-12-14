package com.uai.hackaton_base.modules.requirements.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum RiskStatus {
    OPEN("Abierto"),
    MITIGATED("Mitigado");

    private final String label;
}
