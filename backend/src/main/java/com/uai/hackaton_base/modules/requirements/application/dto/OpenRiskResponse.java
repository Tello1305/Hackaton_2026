package com.uai.hackaton_base.modules.requirements.application.dto;

/** Un riesgo abierto junto con el requerimiento al que pertenece. */
public record OpenRiskResponse(String requirementCode, String requirementTitle, RiskResponse risk) {
}
