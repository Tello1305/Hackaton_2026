package com.uai.hackaton_base.modules.requirements.application;

import java.util.Collection;
import com.uai.hackaton_base.modules.requirements.application.dto.RequirementFilter;
import com.uai.hackaton_base.modules.requirements.domain.ProgressUpdate;
import com.uai.hackaton_base.modules.requirements.domain.Requirement;
import com.uai.hackaton_base.modules.requirements.domain.RequirementStatus;
import com.uai.hackaton_base.shared.time.DateRange;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Arma la búsqueda de requerimientos a partir de los filtros que llegan.
 * Solo se añaden las condiciones de los filtros que la persona usó.
 */
final class RequirementSpecifications {

    /** Reconoce "REQ-12", "req 012" o "12" para buscar por código. */
    private static final Pattern CODE = Pattern.compile("(?i)^(?:req[-\\s]*)?0*(\\d{1,9})$");

    private RequirementSpecifications() {
    }

    /**
     * @param projectIds proyectos en los que se busca (los que la persona puede ver); nunca vacío
     * @param ownerId    si viene, solo los requerimientos que registró esa persona (un cliente ve solo los suyos)
     */
    static Specification<Requirement> matching(RequirementFilter filter, DateRange range, Collection<Long> projectIds,
                                               Long ownerId) {
        return (root, query, cb) -> {
            List<Predicate> conditions = new ArrayList<>();
            conditions.add(root.get("project").get("id").in(projectIds));
            if (ownerId != null) {
                conditions.add(cb.equal(root.get("createdBy").get("id"), ownerId));
            }

            if (filter.status() != null) {
                conditions.add(cb.equal(root.get("status"), filter.status()));
            }
            if (filter.priority() != null) {
                conditions.add(cb.equal(root.get("priority"), filter.priority()));
            }
            if (Boolean.TRUE.equals(filter.awaitingApproval())) {
                conditions.add(cb.equal(root.get("status"), RequirementStatus.CLOSED));
                conditions.add(cb.isNull(root.get("approvedAt")));
            }

            String search = filter.search() == null ? "" : filter.search().trim();
            if (!search.isEmpty()) {
                String pattern = "%" + search.toLowerCase() + "%";
                List<Predicate> anyOf = new ArrayList<>();
                anyOf.add(cb.like(cb.lower(root.get("title")), pattern));
                anyOf.add(cb.like(cb.lower(cb.coalesce(root.get("description"), "")), pattern));
                Matcher code = CODE.matcher(search);
                if (code.matches()) {
                    anyOf.add(cb.equal(root.get("id"), Long.valueOf(code.group(1))));
                }
                conditions.add(cb.or(anyOf.toArray(Predicate[]::new)));
            }

            if (range.bounded()) {
                // Con actividad en el rango: se registró en esos días o recibió algún avance en esos días
                Predicate createdInRange = cb.and(
                        cb.greaterThanOrEqualTo(root.get("createdAt"), range.start()),
                        cb.lessThan(root.get("createdAt"), range.end()));

                Subquery<Long> updatesInRange = query.subquery(Long.class);
                Root<ProgressUpdate> update = updatesInRange.from(ProgressUpdate.class);
                updatesInRange.select(update.get("id")).where(
                        cb.equal(update.get("requirement"), root),
                        cb.greaterThanOrEqualTo(update.get("createdAt"), range.start()),
                        cb.lessThan(update.get("createdAt"), range.end()));

                conditions.add(cb.or(createdInRange, cb.exists(updatesInRange)));
            }

            return cb.and(conditions.toArray(Predicate[]::new));
        };
    }
}
