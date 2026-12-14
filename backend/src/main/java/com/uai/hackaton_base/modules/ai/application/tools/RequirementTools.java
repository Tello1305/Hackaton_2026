package com.uai.hackaton_base.modules.ai.application.tools;

import com.uai.hackaton_base.modules.reports.application.DeployReportService;
import com.uai.hackaton_base.modules.reports.application.dto.ReportSummaryResponse;
import com.uai.hackaton_base.modules.requirements.application.RequirementInsightsService;
import com.uai.hackaton_base.modules.requirements.application.RequirementService;
import com.uai.hackaton_base.modules.requirements.application.dto.OpenRiskResponse;
import com.uai.hackaton_base.modules.requirements.application.dto.ProgressUpdateResponse;
import com.uai.hackaton_base.modules.requirements.application.dto.ProjectOverview;
import com.uai.hackaton_base.modules.requirements.application.dto.RequirementDetailResponse;
import com.uai.hackaton_base.modules.requirements.application.dto.RequirementFilter;
import com.uai.hackaton_base.modules.requirements.application.dto.RequirementResponse;
import com.uai.hackaton_base.modules.requirements.application.dto.RiskResponse;
import com.uai.hackaton_base.modules.requirements.domain.Priority;
import com.uai.hackaton_base.modules.requirements.domain.RequirementStatus;
import com.uai.hackaton_base.modules.requirements.domain.RiskStatus;
import com.uai.hackaton_base.shared.exception.BadRequestException;
import com.uai.hackaton_base.shared.exception.ResourceNotFoundException;
import com.uai.hackaton_base.shared.time.DateRanges;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lo que el asistente puede consultar sobre los requerimientos.
 *
 * Cada método @Tool es una consulta que la IA decide cuándo usar; su "description" es lo que la IA lee
 * para saber para qué sirve. Todas son de solo lectura: el asistente informa, no registra ni modifica.
 * Delegan en los Services (ahí viven las reglas) y devuelven datos sencillos, con las fechas ya en hora local.
 */
@Component
public class RequirementTools {

    private static final int MAX_REQUIREMENTS = 30;
    private static final int MAX_UPDATES = 40;
    private static final int UPDATES_IN_DETAIL = 10;
    private static final Pattern CODE = Pattern.compile("(?i)^\\s*(?:req[-\\s]*)?0*(\\d{1,9})\\s*$");

    private final RequirementService requirementService;
    private final RequirementInsightsService insightsService;
    private final DeployReportService reportService;
    private final DateRanges dateRanges;
    private final DateTimeFormatter dateTime;

    public RequirementTools(RequirementService requirementService, RequirementInsightsService insightsService,
                            DeployReportService reportService, DateRanges dateRanges) {
        this.requirementService = requirementService;
        this.insightsService = insightsService;
        this.reportService = reportService;
        this.dateRanges = dateRanges;
        this.dateTime = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(dateRanges.zone());
    }

    // ---------------------------------------------------------------- Herramientas

    @Tool(description = """
            Resumen general del proyecto ahora mismo: cuántos requerimientos hay en total, pendientes, en progreso             y cerrados, el avance promedio de los abiertos, cuántos riesgos siguen abiertos y qué requerimientos             llevan días sin actividad. Incluye la fecha de hoy. Úsala para "cómo va el proyecto" o para un panorama.""")
    public Resumen resumenDelProyecto() {
        ProjectOverview overview = insightsService.overview();
        return new Resumen(
                today(),
                overview.total(), overview.pending(), overview.inProgress(), overview.closed(),
                overview.averageProgressOfOpen(),
                overview.openRisks(),
                overview.daysWithoutActivity(),
                overview.withoutRecentActivity().stream().map(this::line).toList(),
                format(overview.lastActivityAt()));
    }

    @Tool(description = """
            Busca requerimientos y devuelve una lista con su código, título, prioridad, estado, porcentaje de avance,             riesgos abiertos y última actividad. Sin filtros devuelve los de actividad más reciente.             Úsala para listar, contar o encontrar un requerimiento por su nombre.""")
    public Object buscarRequerimientos(
            @ToolParam(required = false, description = "Texto que debe aparecer en el título o la descripción") String texto,
            @ToolParam(required = false, description = "Estado: PENDIENTE, EN_PROGRESO o CERRADO") String estado,
            @ToolParam(required = false, description = "Prioridad: ALTA, MEDIA o BAJA") String prioridad,
            @ToolParam(required = false, description = "Solo con actividad desde esta fecha, formato AAAA-MM-DD") String desde,
            @ToolParam(required = false, description = "Solo con actividad hasta esta fecha, formato AAAA-MM-DD") String hasta
    ) {
        try {
            RequirementFilter filter = new RequirementFilter(texto, status(estado), priority(prioridad), date(desde), date(hasta));
            var page = requirementService.list(filter, PageRequest.of(0, MAX_REQUIREMENTS, Sort.by(Sort.Order.desc("updatedAt"))));
            return new ListaDeRequerimientos(page.getTotalElements(), page.getContent().stream().map(this::line).toList());
        } catch (BadRequestException | IllegalArgumentException ex) {
            return new Aviso(ex.getMessage());
        }
    }

    @Tool(description = """
            Detalle completo de un requerimiento: descripción, prioridad, estado, porcentaje de avance, quién lo pidió,             sus últimos avances con fecha y autor, sus riesgos y los datos de su cierre.             Úsala cuando pregunten por un requerimiento concreto, por ejemplo "cómo va REQ-012".""")
    public Object verRequerimiento(
            @ToolParam(description = "Código del requerimiento, por ejemplo REQ-012 (también vale solo el número)") String codigo
    ) {
        Matcher code = CODE.matcher(codigo == null ? "" : codigo);
        if (!code.matches()) {
            return new Aviso("\"" + codigo + "\" no es un código válido. Los códigos tienen la forma REQ-012");
        }
        try {
            RequirementDetailResponse detail = requirementService.get(Long.valueOf(code.group(1)));
            return new Detalle(
                    detail.code(), detail.title(), detail.description(),
                    detail.priority().getLabel(), detail.status().getLabel(), detail.progress(),
                    detail.createdBy().name(), format(detail.createdAt()),
                    detail.updates().size(),
                    detail.updates().stream().limit(UPDATES_IN_DETAIL).map(this::line).toList(),
                    detail.risks().stream().map(this::line).toList(),
                    format(detail.closedAt()),
                    detail.closedBy() == null ? null : detail.closedBy().name(),
                    detail.closureNote());
        } catch (ResourceNotFoundException ex) {
            return new Aviso("No existe ningún requerimiento con el código " + codigo.trim().toUpperCase(Locale.ROOT));
        }
    }

    @Tool(description = """
            Avances registrados entre dos fechas, de todos los requerimientos, del más reciente al más antiguo.             Sin fechas devuelve los de los últimos 7 días. Incluye la fecha de hoy.             Úsala para "qué se avanzó hoy", "esta semana" o en un rango de fechas.""")
    public Object avancesPorFecha(
            @ToolParam(required = false, description = "Fecha inicial, formato AAAA-MM-DD") String desde,
            @ToolParam(required = false, description = "Fecha final, formato AAAA-MM-DD") String hasta
    ) {
        try {
            LocalDate from = date(desde);
            LocalDate to = date(hasta);
            if (from == null && to == null) {
                to = LocalDate.now(dateRanges.zone());
                from = to.minusDays(6);
            }
            var page = requirementService.feed(from, to, PageRequest.of(0, MAX_UPDATES));
            return new ListaDeAvances(today(), String.valueOf(from), String.valueOf(to), page.getTotalElements(),
                    page.getContent().stream().map(this::line).toList());
        } catch (BadRequestException | IllegalArgumentException ex) {
            return new Aviso(ex.getMessage());
        }
    }

    @Tool(description = """
            Riesgos que siguen abiertos en requerimientos que aún no están cerrados, con su nivel, su descripción             y el plan de mitigación. Úsala para "qué riesgos hay" o "qué necesita atención".""")
    public List<RiesgoAbierto> riesgosAbiertos() {
        return insightsService.openRisks().stream().map(this::line).toList();
    }

    @Tool(description = """
            Los últimos reportes de avance generados (normalmente uno por despliegue), con su periodo y sus cifras.             Úsala para "cuál fue el último reporte" o "cuándo fue el último despliegue reportado".""")
    public List<Reporte> ultimosReportes() {
        return reportService.list(PageRequest.of(0, 5)).getContent().stream().map(this::line).toList();
    }

    // ---------------------------------------------------------------- Lo que devuelve cada herramienta

    public record Aviso(String aviso) {
    }

    public record Resumen(String hoy, long total, long pendientes, long enProgreso, long cerrados,
                          int avancePromedioDeLosAbiertos, long riesgosAbiertos, int diasParaConsiderarSinActividad,
                          List<Requerimiento> abiertosSinActividadReciente, String ultimaActividad) {
    }

    public record Requerimiento(String codigo, String titulo, String prioridad, String estado, int avance,
                                long riesgosAbiertos, String ultimaActividad) {
    }

    public record ListaDeRequerimientos(long totalEncontrados, List<Requerimiento> requerimientos) {
    }

    public record Avance(String fecha, String requerimiento, String autor, int quedaEn, String descripcion, int evidencias) {
    }

    public record ListaDeAvances(String hoy, String desde, String hasta, long totalEncontrados, List<Avance> avances) {
    }

    public record Riesgo(String estado, String nivel, String descripcion, String mitigacion, String registrado) {
    }

    public record RiesgoAbierto(String requerimiento, String nivel, String descripcion, String planDeMitigacion, String registrado) {
    }

    public record Detalle(String codigo, String titulo, String descripcion, String prioridad, String estado, int avance,
                          String pedidoPor, String registrado, int totalDeAvances, List<Avance> ultimosAvances,
                          List<Riesgo> riesgos, String cerradoEl, String cerradoPor, String notaDeCierre) {
    }

    public record Reporte(String nombre, String desde, String hasta, int avances, int requerimientosConAvance,
                          int cerrados, int riesgosAbiertos, String resumenRedactadoPor) {
    }

    // ---------------------------------------------------------------- Apoyo

    private Requerimiento line(RequirementResponse requirement) {
        return new Requerimiento(requirement.code(), requirement.title(), requirement.priority().getLabel(),
                requirement.status().getLabel(), requirement.progress(), requirement.openRisks(), format(requirement.updatedAt()));
    }

    private Avance line(ProgressUpdateResponse update) {
        return new Avance(format(update.createdAt()), update.requirementCode() + " " + update.requirementTitle(),
                update.author().name(), update.percent(), update.description(), update.evidences().size());
    }

    private Riesgo line(RiskResponse risk) {
        return new Riesgo(risk.status() == RiskStatus.OPEN ? "Abierto" : "Mitigado", risk.level().getLabel(),
                risk.description(), risk.mitigation(), format(risk.createdAt()));
    }

    private RiesgoAbierto line(OpenRiskResponse open) {
        return new RiesgoAbierto(open.requirementCode() + " " + open.requirementTitle(), open.risk().level().getLabel(),
                open.risk().description(), open.risk().mitigation(), format(open.risk().createdAt()));
    }

    private Reporte line(ReportSummaryResponse report) {
        return new Reporte(report.name(),
                report.periodStart() == null ? "el inicio del proyecto" : format(report.periodStart()),
                format(report.periodEnd()), report.updatesCount(), report.requirementsCount(), report.closedCount(),
                report.openRisksCount(), report.aiGenerated() ? "la IA" : "el sistema (resumen automático)");
    }

    private String today() {
        return LocalDate.now(dateRanges.zone()).toString();
    }

    private String format(Instant instant) {
        return instant == null ? null : dateTime.format(instant);
    }

    /** Acepta el estado en español o como lo guarda el sistema: "en progreso", "EN_PROGRESO", "IN_PROGRESS"... */
    private static RequirementStatus status(String value) {
        return switch (normalize(value)) {
            case "" -> null;
            case "PENDIENTE", "PENDIENTES", "PENDING" -> RequirementStatus.PENDING;
            case "EN_PROGRESO", "EN_CURSO", "IN_PROGRESS" -> RequirementStatus.IN_PROGRESS;
            case "CERRADO", "CERRADOS", "CLOSED" -> RequirementStatus.CLOSED;
            default -> throw new IllegalArgumentException("Estado no reconocido: " + value + ". Usa PENDIENTE, EN_PROGRESO o CERRADO");
        };
    }

    private static Priority priority(String value) {
        return switch (normalize(value)) {
            case "" -> null;
            case "ALTA", "HIGH" -> Priority.HIGH;
            case "MEDIA", "MEDIUM" -> Priority.MEDIUM;
            case "BAJA", "LOW" -> Priority.LOW;
            default -> throw new IllegalArgumentException("Prioridad no reconocida: " + value + ". Usa ALTA, MEDIA o BAJA");
        };
    }

    private static LocalDate date(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Fecha no válida: " + value + ". Usa el formato AAAA-MM-DD, por ejemplo 2026-12-14");
        }
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
    }
}
