package com.uai.hackaton_base.modules.requirements.application.dto;

/** Un riesgo abierto junto con el requerimiento y el proyecto a los que pertenece. */
public record OpenRiskResponse(String requirementCode, String requirementTitle, String projectName, RiskResponse risk) {
}
