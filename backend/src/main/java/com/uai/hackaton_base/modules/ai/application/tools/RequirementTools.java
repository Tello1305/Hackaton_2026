package com.uai.hackaton_base.modules.ai.application.tools;

import com.uai.hackaton_base.modules.projects.application.ProjectService;
import com.uai.hackaton_base.modules.projects.application.dto.ProjectResponse;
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
import com.uai.hackaton_base.modules.requirements.application.dto.ReviewResponse;
import com.uai.hackaton_base.modules.requirements.application.dto.RiskResponse;
import com.uai.hackaton_base.modules.requirements.domain.ReviewDecision;
import com.uai.hackaton_base.modules.requirements.domain.Priority;
import com.uai.hackaton_base.modules.requirements.domain.RequirementStatus;
import com.uai.hackaton_base.modules.requirements.domain.RiskStatus;
import com.uai.hackaton_base.modules.users.domain.User;
import com.uai.hackaton_base.modules.users.infrastructure.UserRepository;
import com.uai.hackaton_base.shared.exception.BadRequestException;
import com.uai.hackaton_base.shared.exception.ResourceNotFoundException;
import com.uai.hackaton_base.shared.time.DateRanges;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lo que el asistente puede consultar sobre los proyectos y sus requerimientos.
 *
 * Cada método @Tool es una consulta que la IA decide cuándo usar; su "description" es lo que la IA lee
 * para saber para qué sirve. Todas son de solo lectura: el asistente informa, no registra ni modifica.
 *
 * Cada consulta se hace en nombre de la persona que conversa (llega en el ToolContext), así que el asistente
 * solo ve los proyectos que esa persona puede ver. Delegan en los Services, donde viven las reglas.
 */
@Component
public class RequirementTools {

    /** Clave con la que AssistantService pasa el id de la persona que conversa. */
    public static final String USER_ID = "userId";

    private static final int MAX_REQUIREMENTS = 30;
    private static final int MAX_UPDATES = 40;
    private static final int UPDATES_IN_DETAIL = 10;
    private static final Pattern CODE = Pattern.compile("(?i)^\\s*(?:req[-\\s]*)?0*(\\d{1,9})\\s*$");

    private final RequirementService requirementService;
    private final RequirementInsightsService insightsService;
    private final DeployReportService reportService;
    private final ProjectService projectService;
    private final UserRepository userRepository;
    private final DateRanges dateRanges;
    private final DateTimeFormatter dateTime;

    public RequirementTools(RequirementService requirementService, RequirementInsightsService insightsService,
                            DeployReportService reportService, ProjectService projectService,
                            UserRepository userRepository, DateRanges dateRanges) {
        this.requirementService = requirementService;
        this.insightsService = insightsService;
        this.reportService = reportService;
        this.projectService = projectService;
        this.userRepository = userRepository;
        this.dateRanges = dateRanges;
        this.dateTime = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(dateRanges.zone());
    }

    // ---------------------------------------------------------------- Herramientas

    @Tool(description = """
            Los proyectos que la persona puede ver, cada uno con su cliente, su estado y sus cifras: requerimientos             totales, pendientes, en progreso y cerrados, avance promedio y riesgos abiertos.             Úsala para "qué proyectos tengo" o para comparar proyectos.""")
    public Object misProyectos(ToolContext context) {
        User user;
        try {
            user = user(context);
        } catch (AccessDeniedException ex) {
            return new Aviso(ex.getMessage());
        }
        Map<Long, ProjectOverview> figures = new HashMap<>();
        for (ProjectOverview overview : insightsService.overviewByProject(user)) {
            figures.put(overview.project().id(), overview);
        }
        return projectService.list(user).stream().map(project -> {
            ProjectOverview overview = figures.get(project.id());
            return new Proyecto(project.name(), project.client(), project.status().getLabel(),
                    overview == null ? 0 : overview.total(),
                    overview == null ? 0 : overview.pending(),
                    overview == null ? 0 : overview.inProgress(),
                    overview == null ? 0 : overview.closed(),
                    overview == null ? 0 : overview.averageProgressOfOpen(),
                    overview == null ? 0 : overview.openRisks());
        }).toList();
    }

    @Tool(description = """
            Resumen de cómo va un proyecto ahora mismo (o todos los proyectos de la persona juntos, si no se indica             ninguno): requerimientos totales, pendientes, en progreso y cerrados, avance promedio de los abiertos,             riesgos abiertos y requerimientos que llevan días sin actividad. Incluye la fecha de hoy.             Úsala para "cómo va el proyecto" o para un panorama.""")
    public Object resumenDelProyecto(
            @ToolParam(required = false, description = "Nombre del proyecto. Vacío = todos los proyectos de la persona") String proyecto,
            ToolContext context
    ) {
        try {
            User user = user(context);
            ProjectResponse project = project(user, proyecto);
            ProjectOverview overview = insightsService.overview(user, project == null ? null : project.id());
            return new Resumen(
                    today(),
                    project == null ? "Todos tus proyectos" : project.name(),
                    overview.total(), overview.pending(), overview.inProgress(), overview.closed(),
                    overview.averageProgressOfOpen(),
                    overview.openRisks(),
                    overview.daysWithoutActivity(),
                    overview.withoutRecentActivity().stream().map(this::line).toList(),
                    format(overview.lastActivityAt()));
        } catch (BadRequestException | IllegalArgumentException | AccessDeniedException ex) {
            return new Aviso(ex.getMessage());
        }
    }

    @Tool(description = """
            Busca requerimientos y devuelve una lista con su código, título, proyecto, prioridad, estado, porcentaje             de avance, riesgos abiertos y última actividad. Sin filtros devuelve los de actividad más reciente.             Úsala para listar, contar o encontrar un requerimiento por su nombre.""")
    public Object buscarRequerimientos(
            @ToolParam(required = false, description = "Texto que debe aparecer en el título o la descripción") String texto,
            @ToolParam(required = false, description = "Estado: PENDIENTE, EN_PROGRESO o CERRADO") String estado,
            @ToolParam(required = false, description = "Prioridad: ALTA, MEDIA o BAJA") String prioridad,
            @ToolParam(required = false, description = "Solo con actividad desde esta fecha, formato AAAA-MM-DD") String desde,
            @ToolParam(required = false, description = "Solo con actividad hasta esta fecha, formato AAAA-MM-DD") String hasta,
            @ToolParam(required = false, description = "Nombre del proyecto. Vacío = todos los proyectos de la persona") String proyecto,
            ToolContext context
    ) {
        try {
            User user = user(context);
            ProjectResponse project = project(user, proyecto);
            RequirementFilter filter = new RequirementFilter(texto, status(estado), priority(prioridad), date(desde), date(hasta),
                    project == null ? null : project.id());
            var page = requirementService.list(filter, PageRequest.of(0, MAX_REQUIREMENTS, Sort.by(Sort.Order.desc("updatedAt"))), user);
            return new ListaDeRequerimientos(page.getTotalElements(), page.getContent().stream().map(this::line).toList());
        } catch (BadRequestException | IllegalArgumentException | AccessDeniedException ex) {
            return new Aviso(ex.getMessage());
        }
    }

    @Tool(description = """
            Detalle completo de un requerimiento: proyecto, descripción, prioridad, estado, porcentaje de avance,             quién lo pidió, sus últimos avances con fecha y autor, sus riesgos, los datos de su cierre y la conformidad             del cliente (si ya la dio, si está pendiente o si lo devolvió y por qué).             Úsala cuando pregunten por un requerimiento concreto, por ejemplo "cómo va REQ-012".""")
    public Object verRequerimiento(
            @ToolParam(description = "Código del requerimiento, por ejemplo REQ-012 (también vale solo el número)") String codigo,
            ToolContext context
    ) {
        Matcher code = CODE.matcher(codigo == null ? "" : codigo);
        if (!code.matches()) {
            return new Aviso("\"" + codigo + "\" no es un código válido. Los códigos tienen la forma REQ-012");
        }
        String shown = codigo.trim().toUpperCase(Locale.ROOT);
        try {
            RequirementDetailResponse detail = requirementService.get(Long.valueOf(code.group(1)), user(context));
            return new Detalle(
                    detail.code(), detail.title(), detail.project() == null ? null : detail.project().name(),
                    detail.description(),
                    detail.priority().getLabel(), detail.status().getLabel(), detail.progress(),
                    detail.createdBy().name(), format(detail.createdAt()),
                    detail.updates().size(),
                    detail.updates().stream().limit(UPDATES_IN_DETAIL).map(this::line).toList(),
                    detail.risks().stream().map(this::line).toList(),
                    format(detail.closedAt()),
                    detail.closedBy() == null ? null : detail.closedBy().name(),
                    detail.closureNote(),
                    conformityOf(detail),
                    detail.reviews().stream().map(this::line).toList());
        } catch (ResourceNotFoundException | AccessDeniedException ex) {
            // Si existe pero es de un proyecto ajeno, se responde igual que si no existiera
            return new Aviso("No existe ningún requerimiento con el código " + shown + " en tus proyectos");
        }
    }

    @Tool(description = """
            Avances registrados entre dos fechas, del más reciente al más antiguo. Sin fechas devuelve los de los             últimos 7 días. Incluye la fecha de hoy.             Úsala para "qué se avanzó hoy", "esta semana" o en un rango de fechas.""")
    public Object avancesPorFecha(
            @ToolParam(required = false, description = "Fecha inicial, formato AAAA-MM-DD") String desde,
            @ToolParam(required = false, description = "Fecha final, formato AAAA-MM-DD") String hasta,
            @ToolParam(required = false, description = "Nombre del proyecto. Vacío = todos los proyectos de la persona") String proyecto,
            ToolContext context
    ) {
        try {
            User user = user(context);
            ProjectResponse project = project(user, proyecto);
            LocalDate from = date(desde);
            LocalDate to = date(hasta);
            if (from == null && to == null) {
                to = LocalDate.now(dateRanges.zone());
                from = to.minusDays(6);
            }
            var page = requirementService.feed(from, to, project == null ? null : project.id(), PageRequest.of(0, MAX_UPDATES), user);
            return new ListaDeAvances(today(), String.valueOf(from), String.valueOf(to), page.getTotalElements(),
                    page.getContent().stream().map(this::line).toList());
        } catch (BadRequestException | IllegalArgumentException | AccessDeniedException ex) {
            return new Aviso(ex.getMessage());
        }
    }

    @Tool(description = """
            Riesgos que siguen abiertos en requerimientos que aún no están cerrados, con su proyecto, su nivel, su             descripción y el plan de mitigación. Úsala para "qué riesgos hay" o "qué necesita atención".""")
    public Object riesgosAbiertos(
            @ToolParam(required = false, description = "Nombre del proyecto. Vacío = todos los proyectos de la persona") String proyecto,
            ToolContext context
    ) {
        try {
            User user = user(context);
            ProjectResponse project = project(user, proyecto);
            return insightsService.openRisks(user, project == null ? null : project.id()).stream().map(this::line).toList();
        } catch (IllegalArgumentException | AccessDeniedException ex) {
            return new Aviso(ex.getMessage());
        }
    }

    @Tool(description = """
            Los últimos reportes de avance generados (normalmente uno por despliegue), con su proyecto, su periodo             y sus cifras. Úsala para "cuál fue el último reporte" o "cuándo fue el último despliegue reportado".""")
    public Object ultimosReportes(
            @ToolParam(required = false, description = "Nombre del proyecto. Vacío = todos los proyectos de la persona") String proyecto,
            ToolContext context
    ) {
        try {
            User user = user(context);
            ProjectResponse project = project(user, proyecto);
            return reportService.list(PageRequest.of(0, 5), project == null ? null : project.id(), user)
                    .getContent().stream().map(this::line).toList();
        } catch (IllegalArgumentException | AccessDeniedException ex) {
            return new Aviso(ex.getMessage());
        }
    }

    // ---------------------------------------------------------------- Lo que devuelve cada herramienta

    public record Aviso(String aviso) {
    }

    public record Proyecto(String nombre, String cliente, String estado, long requerimientos, long pendientes,
                           long enProgreso, long cerrados, int avancePromedioDeLosAbiertos, long riesgosAbiertos) {
    }

    public record Resumen(String hoy, String proyecto, long total, long pendientes, long enProgreso, long cerrados,
                          int avancePromedioDeLosAbiertos, long riesgosAbiertos, int diasParaConsiderarSinActividad,
                          List<Requerimiento> abiertosSinActividadReciente, String ultimaActividad) {
    }

    public record Requerimiento(String codigo, String titulo, String proyecto, String prioridad, String estado, int avance,
                                long riesgosAbiertos, String ultimaActividad) {
    }

    public record ListaDeRequerimientos(long totalEncontrados, List<Requerimiento> requerimientos) {
    }

    public record Avance(String fecha, String requerimiento, String proyecto, String autor, int quedaEn,
                         String descripcion, int evidencias) {
    }

    public record ListaDeAvances(String hoy, String desde, String hasta, long totalEncontrados, List<Avance> avances) {
    }

    public record Riesgo(String estado, String nivel, String descripcion, String mitigacion, String registrado) {
    }

    public record RiesgoAbierto(String requerimiento, String proyecto, String nivel, String descripcion,
                                String planDeMitigacion, String registrado) {
    }

    public record Detalle(String codigo, String titulo, String proyecto, String descripcion, String prioridad, String estado,
                          int avance, String pedidoPor, String registrado, int totalDeAvances, List<Avance> ultimosAvances,
                          List<Riesgo> riesgos, String cerradoEl, String cerradoPor, String notaDeCierre,
                          String conformidadDelCliente, List<RespuestaDelCliente> respuestasDelCliente) {
    }

    public record RespuestaDelCliente(String fecha, String decision, String comentario, String autor) {
    }

    public record Reporte(String nombre, String proyecto, String desde, String hasta, int avances, int requerimientosConAvance,
                          int cerrados, int riesgosAbiertos, String resumenRedactadoPor) {
    }

    // ---------------------------------------------------------------- Apoyo

    /** La persona en cuyo nombre se consulta. Se vuelve a leer para tener su rol y su estado actuales. */
    private User user(ToolContext context) {
        Object id = context == null ? null : context.getContext().get(USER_ID);
        if (!(id instanceof Long userId)) {
            throw new AccessDeniedException("No se sabe quién hace la consulta");
        }
        return userRepository.findById(userId)
                .filter(User::isActive)
                .orElseThrow(() -> new AccessDeniedException("La cuenta ya no está activa"));
    }

    /** Busca por nombre entre los proyectos de la persona. Vacío = ninguno en particular. */
    private ProjectResponse project(User user, String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        String wanted = name.trim().toLowerCase(Locale.ROOT);
        List<ProjectResponse> mine = projectService.list(user);
        List<ProjectResponse> exact = mine.stream().filter(project -> project.name().toLowerCase(Locale.ROOT).equals(wanted)).toList();
        List<ProjectResponse> matches = !exact.isEmpty() ? exact
                : mine.stream().filter(project -> project.name().toLowerCase(Locale.ROOT).contains(wanted)).toList();
        if (matches.size() == 1) {
            return matches.get(0);
        }
        String names = String.join(", ", mine.stream().map(ProjectResponse::name).toList());
        throw new IllegalArgumentException(matches.isEmpty()
                ? "No tienes ningún proyecto llamado \"" + name.trim() + "\". Tus proyectos: " + (names.isEmpty() ? "ninguno" : names)
                : "Hay varios proyectos que coinciden con \"" + name.trim() + "\": "
                        + String.join(", ", matches.stream().map(ProjectResponse::name).toList()));
    }

    private Requerimiento line(RequirementResponse requirement) {
        return new Requerimiento(requirement.code(), requirement.title(),
                requirement.project() == null ? null : requirement.project().name(),
                requirement.priority().getLabel(), requirement.status().getLabel(), requirement.progress(),
                requirement.openRisks(), format(requirement.updatedAt()));
    }

    private Avance line(ProgressUpdateResponse update) {
        return new Avance(format(update.createdAt()), update.requirementCode() + " " + update.requirementTitle(),
                update.projectName(), update.author().name(), update.percent(), update.description(), update.evidences().size());
    }

    /** Solo aplica a los requerimientos que el equipo ya cerró. */
    private String conformityOf(RequirementDetailResponse detail) {
        if (detail.closedAt() == null) {
            return null;
        }
        return detail.approvedAt() == null
                ? "Pendiente: el cliente todavía no ha dado su conformidad"
                : "Conforme desde el " + format(detail.approvedAt()) + ", dada por " + detail.approvedBy().name();
    }

    private RespuestaDelCliente line(ReviewResponse review) {
        return new RespuestaDelCliente(format(review.createdAt()),
                review.decision() == ReviewDecision.APPROVED ? "Dio su conformidad" : "Lo devolvió al equipo",
                review.comment(), review.author().name());
    }

    private Riesgo line(RiskResponse risk) {
        return new Riesgo(risk.status() == RiskStatus.OPEN ? "Abierto" : "Mitigado", risk.level().getLabel(),
                risk.description(), risk.mitigation(), format(risk.createdAt()));
    }

    private RiesgoAbierto line(OpenRiskResponse open) {
        return new RiesgoAbierto(open.requirementCode() + " " + open.requirementTitle(), open.projectName(),
                open.risk().level().getLabel(), open.risk().description(), open.risk().mitigation(), format(open.risk().createdAt()));
    }

    private Reporte line(ReportSummaryResponse report) {
        return new Reporte(report.name(), report.project() == null ? null : report.project().name(),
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
