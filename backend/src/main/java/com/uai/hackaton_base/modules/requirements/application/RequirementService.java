package com.uai.hackaton_base.modules.requirements.application;

import com.uai.hackaton_base.modules.projects.application.ProjectAccessService;
import com.uai.hackaton_base.modules.projects.application.dto.ProjectSummary;
import com.uai.hackaton_base.modules.projects.domain.Project;
import com.uai.hackaton_base.modules.requirements.application.dto.CloseRequest;
import com.uai.hackaton_base.modules.requirements.application.dto.ApproveRequest;
import com.uai.hackaton_base.modules.requirements.application.dto.ReturnRequest;
import com.uai.hackaton_base.modules.requirements.application.dto.ReviewResponse;
import com.uai.hackaton_base.modules.requirements.domain.ClientReview;
import com.uai.hackaton_base.modules.requirements.domain.ReviewDecision;
import com.uai.hackaton_base.modules.requirements.infrastructure.ClientReviewRepository;
import com.uai.hackaton_base.modules.requirements.application.dto.EvidenceResponse;
import com.uai.hackaton_base.modules.requirements.application.dto.MitigateRequest;
import com.uai.hackaton_base.modules.users.application.dto.PersonSummary;
import com.uai.hackaton_base.modules.requirements.application.dto.ProgressUpdateResponse;
import com.uai.hackaton_base.modules.requirements.application.dto.RequirementDetailResponse;
import com.uai.hackaton_base.modules.requirements.application.dto.RequirementFilter;
import com.uai.hackaton_base.modules.requirements.application.dto.RequirementRequest;
import com.uai.hackaton_base.modules.requirements.application.dto.RequirementResponse;
import com.uai.hackaton_base.modules.requirements.application.dto.RiskRequest;
import com.uai.hackaton_base.modules.requirements.application.dto.RiskResponse;
import com.uai.hackaton_base.modules.requirements.domain.Evidence;
import com.uai.hackaton_base.modules.requirements.domain.EvidenceContent;
import com.uai.hackaton_base.modules.requirements.domain.ProgressUpdate;
import com.uai.hackaton_base.modules.requirements.domain.Requirement;
import com.uai.hackaton_base.modules.requirements.domain.RequirementStatus;
import com.uai.hackaton_base.modules.requirements.domain.Risk;
import com.uai.hackaton_base.modules.requirements.domain.RiskStatus;
import com.uai.hackaton_base.modules.requirements.infrastructure.EvidenceContentRepository;
import com.uai.hackaton_base.modules.requirements.infrastructure.EvidenceRepository;
import com.uai.hackaton_base.modules.requirements.infrastructure.ProgressUpdateRepository;
import com.uai.hackaton_base.modules.requirements.infrastructure.RequirementRepository;
import com.uai.hackaton_base.modules.requirements.infrastructure.RiskRepository;
import com.uai.hackaton_base.modules.users.domain.Role;
import com.uai.hackaton_base.modules.users.domain.User;
import com.uai.hackaton_base.modules.users.infrastructure.UserRepository;
import com.uai.hackaton_base.shared.exception.BadRequestException;
import com.uai.hackaton_base.shared.exception.ResourceNotFoundException;
import com.uai.hackaton_base.shared.time.DateRange;
import com.uai.hackaton_base.shared.time.DateRanges;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Reglas de los requerimientos:
 *  - Cada avance pertenece a un requerimiento y deja su porcentaje (0 a 100) como el avance actual.
 *  - Los avances y los riesgos son el historial: no se editan. Solo la gerencia puede borrar uno registrado por error,
 *    y nunca en un requerimiento cerrado.
 *  - Al cerrarlo el equipo, queda esperando la conformidad del cliente: la da (y ya es definitivo) o lo devuelve
 *    con un motivo (y vuelve a estar en progreso).
 *  - Un requerimiento cerrado ya no admite cambios, y conserva su cierre y sus riesgos.
 */
@Service
@RequiredArgsConstructor
public class RequirementService {

    /** Formatos de evidencia aceptados. Son los que el navegador muestra o reproduce directamente. */
    private static final Set<String> EVIDENCE_TYPES = Set.of(
            "image/png", "image/jpeg", "image/webp", "image/gif",
            "video/mp4", "video/webm", "video/quicktime");

    private static final int MAX_FILES_PER_UPDATE = 6;
    private static final int MAX_LINK_LENGTH = 1000;

    /** Columnas por las que se puede ordenar la lista. Cualquier otra se ignora. */
    private static final Set<String> SORTABLE = Set.of("id", "title", "status", "progress", "createdAt", "updatedAt");

    private static final String CLOSED_MESSAGE = "Este requerimiento ya está cerrado y no admite cambios";

    private final RequirementRepository requirementRepository;
    private final ProgressUpdateRepository progressUpdateRepository;
    private final RiskRepository riskRepository;
    private final ClientReviewRepository reviewRepository;
    private final EvidenceRepository evidenceRepository;
    private final EvidenceContentRepository evidenceContentRepository;
    private final UserRepository userRepository;
    private final ProjectAccessService projectAccess;
    private final DateRanges dateRanges;

    @Value("${app.evidence.max-file-mb:25}")
    private long maxFileMb;

    // ---------------------------------------------------------------- Consultas

    /** Lista los requerimientos que la persona puede ver: el equipo, todos los de sus proyectos; un cliente, los suyos. */
    @Transactional(readOnly = true)
    public Page<RequirementResponse> list(RequirementFilter filter, Pageable pageable, User currentUser) {
        DateRange range = dateRanges.of(filter.from(), filter.to());
        Set<Long> projectIds = projectAccess.scope(currentUser, filter.projectId());
        if (projectIds.isEmpty()) {
            return Page.empty(pageable);
        }
        Page<Requirement> page = requirementRepository.findAll(
                RequirementSpecifications.matching(filter, range, projectIds, RequirementAccess.ownerLimit(currentUser)),
                safeSort(pageable));
        Map<Long, Long> openRisks = openRisksOf(page.getContent());
        return page.map(requirement ->
                RequirementResponse.from(requirement, openRisks.getOrDefault(requirement.getId(), 0L)));
    }

    @Transactional(readOnly = true)
    public RequirementDetailResponse get(Long id, User currentUser) {
        return detailOf(find(id, currentUser));
    }

    /**
     * Seguimiento: los avances registrados entre dos fechas, del más reciente al más antiguo.
     * @param projectId solo los de ese proyecto; vacío = todos los que la persona puede ver
     */
    @Transactional(readOnly = true)
    public Page<ProgressUpdateResponse> feed(LocalDate from, LocalDate to, Long projectId, Pageable pageable, User currentUser) {
        DateRange range = dateRanges.of(from, to);
        Set<Long> projectIds = projectAccess.scope(currentUser, projectId);
        if (projectIds.isEmpty()) {
            return Page.empty(pageable);
        }
        Pageable newestFirst = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        Long ownerId = RequirementAccess.ownerLimit(currentUser);
        Page<ProgressUpdate> updates = ownerId == null
                ? progressUpdateRepository.findByRequirementProjectIdInAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                        projectIds, range.start(), range.end(), newestFirst)
                // Un cliente: solo los avances de los requerimientos que registró
                : progressUpdateRepository.findByRequirementProjectIdInAndRequirementCreatedByIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                        projectIds, ownerId, range.start(), range.end(), newestFirst);
        return updates.map(ProgressUpdateResponse::from);
    }

    /**
     * Deja anotado que el cliente ya vio los avances de su requerimiento. Solo cuenta la primera vez, y solo si
     * quien mira es un cliente: que lo abra el equipo no significa que el cliente se haya enterado.
     */
    @Transactional
    public void markSeenByClient(Long requirementId, User currentUser) {
        if (!RequirementAccess.isTeam(currentUser)) {
            progressUpdateRepository.markSeenOfRequirement(requirementId, Instant.now());
        }
    }

    /** Lo mismo para una lista de avances: los que el cliente tuvo delante en su inicio o en el seguimiento. */
    @Transactional
    public void markSeenByClient(Collection<Long> updateIds, User currentUser) {
        if (!RequirementAccess.isTeam(currentUser) && !updateIds.isEmpty()) {
            progressUpdateRepository.markSeen(updateIds, Instant.now());
        }
    }

    /** Devuelve el archivo de una evidencia para verlo o descargarlo. */
    @Transactional(readOnly = true)
    public EvidenceFile loadEvidence(UUID evidenceId) {
        Evidence evidence = evidenceRepository.findById(evidenceId)
                .filter(found -> !found.isExternal())
                .orElseThrow(() -> new ResourceNotFoundException("Archivo no encontrado"));
        EvidenceContent content = evidenceContentRepository.findById(evidenceId)
                .orElseThrow(() -> new ResourceNotFoundException("Archivo no encontrado"));
        return new EvidenceFile(evidence.getFileName(), evidence.getContentType(), content.getData());
    }

    // ---------------------------------------------------------------- Requerimientos

    @Transactional
    public RequirementDetailResponse create(RequirementRequest request, User currentUser) {
        Project project = projectAccess.requireVisible(request.projectId(), currentUser);
        if (project.isArchived()) {
            throw new BadRequestException("El proyecto \"" + project.getName() + "\" está archivado y no admite requerimientos nuevos");
        }
        Requirement requirement = Requirement.builder()
                .project(project)
                .title(request.title().trim())
                .description(clean(request.description()))
                .priority(request.priority())
                .createdBy(userRepository.getReferenceById(currentUser.getId()))
                .build();
        return detailOf(requirementRepository.save(requirement));
    }

    /** Puede editarlo el equipo (gerencia o equipo técnico) o quien lo registró. */
    @Transactional
    public RequirementDetailResponse update(Long id, RequirementRequest request, User currentUser) {
        Requirement requirement = findOpen(id, currentUser);
        boolean isTeam = currentUser.getRole() != Role.USER;
        boolean isOwner = requirement.getCreatedBy().getId().equals(currentUser.getId());
        if (!isTeam && !isOwner) {
            throw new AccessDeniedException("Solo puede editarlo quien lo registró o el equipo");
        }
        requirement.setTitle(request.title().trim());
        requirement.setDescription(clean(request.description()));
        requirement.setPriority(request.priority());
        return savedDetailOf(requirement);
    }

    @Transactional
    public RequirementDetailResponse close(Long id, CloseRequest request, User currentUser) {
        Requirement requirement = findOpen(id, currentUser);
        requirement.setStatus(RequirementStatus.CLOSED);
        requirement.setClosedAt(now());
        requirement.setClosedBy(userRepository.getReferenceById(currentUser.getId()));
        requirement.setClosureNote(request == null ? null : clean(request.note()));
        return savedDetailOf(requirement);
    }

    // ---------------------------------------------------------------- Conformidad del cliente

    /**
     * El cliente da su conformidad a un requerimiento que el equipo cerró. Se da una sola vez y queda registrada
     * con su nombre y su fecha. Solo el cliente o la gerencia: quien hizo el trabajo no lo aprueba.
     */
    @Transactional
    public RequirementDetailResponse approve(Long id, ApproveRequest request, User currentUser) {
        Requirement requirement = findAwaitingApproval(id, currentUser);
        User author = userRepository.getReferenceById(currentUser.getId());
        reviewRepository.saveAndFlush(ClientReview.builder()
                .requirement(requirement)
                .decision(ReviewDecision.APPROVED)
                .comment(request == null ? null : clean(request.comment()))
                .author(author)
                .build());
        requirement.setApprovedAt(now());
        requirement.setApprovedBy(author);
        requirement.setUpdatedAt(now());
        return savedDetailOf(requirement);
    }

    /**
     * El cliente devuelve un requerimiento que el equipo cerró, diciendo qué falta. El requerimiento vuelve a estar
     * en progreso (su cierre se retira) y la devolución queda en el historial.
     */
    @Transactional
    public RequirementDetailResponse returnToTeam(Long id, ReturnRequest request, User currentUser) {
        Requirement requirement = findAwaitingApproval(id, currentUser);
        reviewRepository.saveAndFlush(ClientReview.builder()
                .requirement(requirement)
                .decision(ReviewDecision.RETURNED)
                .comment(request.reason().trim())
                .author(userRepository.getReferenceById(currentUser.getId()))
                .build());
        requirement.setStatus(RequirementStatus.IN_PROGRESS);
        requirement.setClosedAt(null);
        requirement.setClosedBy(null);
        requirement.setClosureNote(null);
        requirement.setUpdatedAt(now());
        return savedDetailOf(requirement);
    }

    /**
     * Borra un requerimiento con todo lo suyo: avances, evidencias y riesgos. No se puede deshacer.
     * Es solo para la gerencia y está pensado para lo que se registró por error.
     */
    @Transactional
    public void delete(Long id, User currentUser) {
        Requirement requirement = find(id, currentUser);
        List<ProgressUpdate> updates = progressUpdateRepository.findByRequirementIdOrderByCreatedAtDescIdDesc(id);
        List<UUID> evidenceIds = updates.stream()
                .flatMap(update -> update.getEvidences().stream())
                .map(Evidence::getId)
                .toList();
        evidenceContentRepository.deleteAllById(evidenceIds);
        progressUpdateRepository.deleteAll(updates);
        List<Evidence> attachments = evidenceRepository.findByRequirementIdOrderByCreatedAtAscFileNameAsc(id);
        evidenceContentRepository.deleteAllById(attachments.stream().map(Evidence::getId).toList());
        evidenceRepository.deleteAll(attachments);
        riskRepository.deleteAll(riskRepository.findByRequirementIdOrderByCreatedAtDescIdDesc(id));
        reviewRepository.deleteAll(reviewRepository.findByRequirementIdOrderByCreatedAtDescIdDesc(id));
        requirementRepository.delete(requirement);
    }

    /**
     * Adjunta imágenes o videos al requerimiento mismo: lo que muestra quien lo pide (el "antes").
     * Puede hacerlo quien lo registró o el equipo, mientras siga abierto. No cuenta como avance.
     */
    @Transactional
    public RequirementDetailResponse addAttachments(Long id, List<MultipartFile> files, User currentUser) {
        List<MultipartFile> attachments = files == null ? List.of()
                : files.stream().filter(file -> file != null && !file.isEmpty()).toList();
        if (attachments.isEmpty()) {
            throw new BadRequestException("Elige al menos una imagen o un video");
        }
        validateEvidences(attachments);

        Requirement requirement = findOpen(id, currentUser);
        boolean isOwner = requirement.getCreatedBy().getId().equals(currentUser.getId());
        if (!RequirementAccess.isTeam(currentUser) && !isOwner) {
            throw new AccessDeniedException("Solo puede adjuntar quien lo registró o el equipo");
        }

        Instant uploadedAt = now();
        for (MultipartFile file : attachments) {
            Evidence saved = evidenceRepository.saveAndFlush(Evidence.builder()
                    .requirement(requirement)
                    .fileName(safeFileName(file.getOriginalFilename()))
                    .contentType(file.getContentType())
                    .size(file.getSize())
                    .createdAt(uploadedAt)
                    .build());
            evidenceContentRepository.save(new EvidenceContent(saved.getId(), bytesOf(file)));
        }
        requirement.setUpdatedAt(now());
        return savedDetailOf(requirement);
    }

    // ---------------------------------------------------------------- Avances

    @Transactional
    public RequirementDetailResponse addProgress(Long id, String description, Integer percent,
                                                 List<MultipartFile> files, List<String> links, User currentUser) {
        String text = clean(description);
        if (text == null) {
            throw new BadRequestException("Describe el avance");
        }
        if (text.length() > 2000) {
            throw new BadRequestException("La descripción admite hasta 2000 caracteres");
        }
        if (percent == null || percent < 0 || percent > 100) {
            throw new BadRequestException("El porcentaje de avance debe estar entre 0 y 100");
        }
        List<MultipartFile> attachments = files == null ? List.of()
                : files.stream().filter(file -> file != null && !file.isEmpty()).toList();
        validateEvidences(attachments);
        List<String> evidenceLinks = validLinks(links);

        Requirement requirement = findOpen(id, currentUser);

        ProgressUpdate update = ProgressUpdate.builder()
                .requirement(requirement)
                .description(text)
                .percent(percent)
                .author(userRepository.getReferenceById(currentUser.getId()))
                .build();
        Instant uploadedAt = now();
        for (MultipartFile file : attachments) {
            update.getEvidences().add(Evidence.builder()
                    .progressUpdate(update)
                    .fileName(safeFileName(file.getOriginalFilename()))
                    .contentType(file.getContentType())
                    .size(file.getSize())
                    .createdAt(uploadedAt)
                    .build());
        }
        // Los enlaces van después de los archivos: así el contenido de cada archivo coincide con su posición
        for (String link : evidenceLinks) {
            update.getEvidences().add(Evidence.builder()
                    .progressUpdate(update)
                    .externalUrl(link)
                    .fileName(nameOfLink(link))
                    .contentType(typeOfLink(link))
                    .size(0)
                    .createdAt(uploadedAt)
                    .build());
        }
        progressUpdateRepository.saveAndFlush(update);

        // El contenido se guarda aparte, con el mismo id que la evidencia
        for (int i = 0; i < attachments.size(); i++) {
            UUID evidenceId = update.getEvidences().get(i).getId();
            evidenceContentRepository.save(new EvidenceContent(evidenceId, bytesOf(attachments.get(i))));
        }

        requirement.setProgress(percent);
        requirement.setStatus(RequirementStatus.IN_PROGRESS);
        requirement.setUpdatedAt(now());
        return savedDetailOf(requirement);
    }

    /**
     * Borra un avance con sus evidencias. El requerimiento vuelve al porcentaje del avance anterior
     * (o a 0 y "pendiente" si no queda ninguno). Solo para la gerencia: sirve para corregir lo registrado por error.
     */
    @Transactional
    public RequirementDetailResponse deleteProgress(Long updateId, User currentUser) {
        ProgressUpdate update = progressUpdateRepository.findById(updateId)
                .orElseThrow(() -> new ResourceNotFoundException("Avance", updateId));
        Requirement requirement = update.getRequirement();
        projectAccess.requireAccess(requirement.getProject(), currentUser);
        requireHistoryOpen(requirement);

        evidenceContentRepository.deleteAllById(update.getEvidences().stream().map(Evidence::getId).toList());
        progressUpdateRepository.delete(update);
        progressUpdateRepository.flush();

        List<ProgressUpdate> remaining = progressUpdateRepository.findByRequirementIdOrderByCreatedAtDescIdDesc(requirement.getId());
        requirement.setProgress(remaining.isEmpty() ? 0 : remaining.get(0).getPercent());
        requirement.setStatus(remaining.isEmpty() ? RequirementStatus.PENDING : RequirementStatus.IN_PROGRESS);
        requirement.setUpdatedAt(now());
        return savedDetailOf(requirement);
    }

    // ---------------------------------------------------------------- Riesgos

    @Transactional
    public RequirementDetailResponse addRisk(Long id, RiskRequest request, User currentUser) {
        Requirement requirement = findOpen(id, currentUser);
        riskRepository.saveAndFlush(Risk.builder()
                .requirement(requirement)
                .description(request.description().trim())
                .level(request.level())
                .mitigation(clean(request.mitigation()))
                .createdBy(userRepository.getReferenceById(currentUser.getId()))
                .build());
        requirement.setUpdatedAt(now());
        return savedDetailOf(requirement);
    }

    /** Marca un riesgo como resuelto. El riesgo sigue en el historial. */
    @Transactional
    public RiskResponse mitigateRisk(Long riskId, MitigateRequest request, User currentUser) {
        Risk risk = riskRepository.findById(riskId)
                .orElseThrow(() -> new ResourceNotFoundException("Riesgo", riskId));
        projectAccess.requireAccess(risk.getRequirement().getProject(), currentUser);
        if (risk.getRequirement().isClosed()) {
            throw new BadRequestException(CLOSED_MESSAGE);
        }
        if (risk.getStatus() == RiskStatus.MITIGATED) {
            throw new BadRequestException("Este riesgo ya estaba mitigado");
        }
        String mitigation = request == null ? null : clean(request.mitigation());
        if (mitigation != null) {
            risk.setMitigation(mitigation);
        }
        risk.setStatus(RiskStatus.MITIGATED);
        risk.setMitigatedAt(now());
        risk.getRequirement().setUpdatedAt(now());
        return RiskResponse.from(risk);
    }

    /** Borra un riesgo, abierto o mitigado. Solo para la gerencia: sirve para corregir lo registrado por error. */
    @Transactional
    public RequirementDetailResponse deleteRisk(Long riskId, User currentUser) {
        Risk risk = riskRepository.findById(riskId)
                .orElseThrow(() -> new ResourceNotFoundException("Riesgo", riskId));
        Requirement requirement = risk.getRequirement();
        projectAccess.requireAccess(requirement.getProject(), currentUser);
        requireHistoryOpen(requirement);

        riskRepository.delete(risk);
        riskRepository.flush();
        requirement.setUpdatedAt(now());
        return savedDetailOf(requirement);
    }

    // ---------------------------------------------------------------- Apoyo

    /** Cuántos riesgos abiertos tiene cada uno de estos requerimientos. */
    public Map<Long, Long> openRisksOf(Collection<Requirement> requirements) {
        Map<Long, Long> counts = new HashMap<>();
        if (requirements.isEmpty()) {
            return counts;
        }
        List<Long> ids = requirements.stream().map(Requirement::getId).toList();
        for (Object[] row : riskRepository.countByStatusPerRequirement(RiskStatus.OPEN, ids)) {
            counts.put((Long) row[0], (Long) row[1]);
        }
        return counts;
    }

    /** Busca el requerimiento y comprueba que la persona puede verlo: por su proyecto y, si es cliente, porque es suyo. */
    private Requirement find(Long id, User currentUser) {
        Requirement requirement = requirementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Requerimiento", id));
        projectAccess.requireAccess(requirement.getProject(), currentUser);
        RequirementAccess.require(requirement, currentUser);
        return requirement;
    }

    /** Busca un requerimiento que el equipo ya cerró y que todavía espera la respuesta del cliente. */
    private Requirement findAwaitingApproval(Long id, User currentUser) {
        Requirement requirement = find(id, currentUser);
        if (!requirement.isClosed()) {
            throw new BadRequestException("Este requerimiento todavía no está terminado: el equipo debe cerrarlo antes de pedir la conformidad");
        }
        if (requirement.getApprovedAt() != null) {
            throw new BadRequestException("Este requerimiento ya tiene la conformidad del cliente");
        }
        return requirement;
    }

    private Requirement findOpen(Long id, User currentUser) {
        Requirement requirement = find(id, currentUser);
        if (requirement.isClosed()) {
            throw new BadRequestException(CLOSED_MESSAGE);
        }
        return requirement;
    }

    /** El historial de un requerimiento cerrado se conserva entero: no se le quitan avances ni riesgos sueltos. */
    private static void requireHistoryOpen(Requirement requirement) {
        if (requirement.isClosed()) {
            throw new BadRequestException(
                    "Este requerimiento ya está cerrado y su historial se conserva. Si fue una prueba, elimina el requerimiento completo.");
        }
    }

    /** Guarda los cambios pendientes y devuelve el requerimiento tal como quedó en la base de datos. */
    private RequirementDetailResponse savedDetailOf(Requirement requirement) {
        return detailOf(requirementRepository.saveAndFlush(requirement));
    }

    private RequirementDetailResponse detailOf(Requirement requirement) {
        Long id = requirement.getId();
        return new RequirementDetailResponse(
                id,
                requirement.getCode(),
                ProjectSummary.from(requirement.getProject()),
                requirement.getTitle(),
                requirement.getDescription(),
                requirement.getPriority(),
                requirement.getStatus(),
                requirement.getProgress(),
                PersonSummary.from(requirement.getCreatedBy()),
                requirement.getCreatedAt(),
                requirement.getUpdatedAt(),
                requirement.getClosedAt(),
                PersonSummary.from(requirement.getClosedBy()),
                requirement.getClosureNote(),
                requirement.isAwaitingApproval(),
                requirement.getApprovedAt(),
                PersonSummary.from(requirement.getApprovedBy()),
                reviewRepository.findByRequirementIdOrderByCreatedAtDescIdDesc(id).stream()
                        .map(ReviewResponse::from).toList(),
                evidenceRepository.findByRequirementIdOrderByCreatedAtAscFileNameAsc(id).stream()
                        .map(EvidenceResponse::from).toList(),
                progressUpdateRepository.findByRequirementIdOrderByCreatedAtDescIdDesc(id).stream()
                        .map(ProgressUpdateResponse::from).toList(),
                riskRepository.findByRequirementIdOrderByCreatedAtDescIdDesc(id).stream()
                        .map(RiskResponse::from).toList());
    }

    /** Deja solo los enlaces escritos y comprueba que sean direcciones http o https. */
    private static List<String> validLinks(List<String> links) {
        List<String> cleaned = links == null ? List.of()
                : links.stream().filter(link -> link != null && !link.isBlank()).map(String::trim).toList();
        if (cleaned.size() > MAX_FILES_PER_UPDATE) {
            throw new BadRequestException("Puedes poner hasta " + MAX_FILES_PER_UPDATE + " enlaces por avance");
        }
        for (String link : cleaned) {
            if (link.length() > MAX_LINK_LENGTH) {
                throw new BadRequestException("El enlace es demasiado largo (máximo " + MAX_LINK_LENGTH + " caracteres)");
            }
            if (!isWebAddress(link)) {
                throw new BadRequestException("\"" + link + "\" no es un enlace válido. Debe empezar por http:// o https://");
            }
        }
        return cleaned;
    }

    private static boolean isWebAddress(String link) {
        try {
            URI uri = new URI(link);
            String scheme = uri.getScheme();
            return uri.getHost() != null && scheme != null
                    && (scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"));
        } catch (URISyntaxException ex) {
            return false;
        }
    }

    /** "https://sitio.com/capturas/despues.png?v=2" -> "despues.png". Si la dirección no trae nombre, el del sitio. */
    private static String nameOfLink(String link) {
        URI uri = URI.create(link);
        String path = uri.getPath() == null ? "" : uri.getPath();
        String last = path.substring(path.lastIndexOf('/') + 1);
        String name = last.isBlank() ? uri.getHost() : last;
        return name.length() > 255 ? name.substring(0, 255) : name;
    }

    /** Por la extensión se sabe si es un video; todo lo demás se trata como imagen. */
    private static String typeOfLink(String link) {
        String name = nameOfLink(link).toLowerCase();
        if (name.endsWith(".mp4")) return "video/mp4";
        if (name.endsWith(".webm")) return "video/webm";
        if (name.endsWith(".mov")) return "video/quicktime";
        if (name.endsWith(".png")) return "image/png";
        if (name.endsWith(".gif")) return "image/gif";
        if (name.endsWith(".webp")) return "image/webp";
        return "image/jpeg";
    }

    private void validateEvidences(List<MultipartFile> files) {
        if (files.size() > MAX_FILES_PER_UPDATE) {
            throw new BadRequestException("Puedes adjuntar hasta " + MAX_FILES_PER_UPDATE + " archivos por avance");
        }
        for (MultipartFile file : files) {
            String name = safeFileName(file.getOriginalFilename());
            if (file.getContentType() == null || !EVIDENCE_TYPES.contains(file.getContentType())) {
                throw new BadRequestException("\"" + name + "\" no es una evidencia válida. "
                        + "Usa imágenes (PNG, JPG, WEBP, GIF) o videos (MP4, WEBM, MOV)");
            }
            if (file.getSize() > maxFileMb * 1024 * 1024) {
                throw new BadRequestException("\"" + name + "\" supera el máximo de " + maxFileMb + " MB por archivo");
            }
        }
    }

    /** Si piden ordenar por una columna que no existe, se usa el orden por defecto en vez de fallar. */
    private Pageable safeSort(Pageable pageable) {
        boolean valid = pageable.getSort().isSorted()
                && pageable.getSort().stream().allMatch(order -> SORTABLE.contains(order.getProperty()));
        Sort sort = valid ? pageable.getSort() : Sort.by(Sort.Order.desc("updatedAt"));
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort.and(Sort.by(Sort.Order.desc("id"))));
    }

    private static byte[] bytesOf(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException ex) {
            throw new UncheckedIOException("No se pudo leer el archivo adjunto", ex);
        }
    }

    /** Se queda solo con el nombre del archivo, sin carpetas ni caracteres raros. */
    private static String safeFileName(String original) {
        String name = original == null ? "" : original.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[\\p{Cntrl}\"]", "").trim();
        if (name.isEmpty()) {
            return "archivo";
        }
        return name.length() > 200 ? name.substring(name.length() - 200) : name;
    }

    /** Texto sin espacios sobrantes; null si quedó vacío. */
    private static String clean(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private static Instant now() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }
}
