package com.uai.hackaton_base.modules.requirements.application;

import com.uai.hackaton_base.modules.requirements.domain.Requirement;
import com.uai.hackaton_base.modules.users.domain.Role;
import com.uai.hackaton_base.modules.users.domain.User;
import org.springframework.security.access.AccessDeniedException;

/**
 * Qué requerimientos puede ver cada persona dentro de sus proyectos. Es la única regla, y vale para todo
 * lo que cuelga de un requerimiento (avances, evidencias, riesgos, conformidad, Excel y asistente):
 *  - La gerencia y el equipo técnico ven todos.
 *  - Un cliente ve solo los que registró él.
 */
public final class RequirementAccess {

    private RequirementAccess() {
    }

    /** Id del cliente al que hay que limitar una consulta, o vacío si la persona ve todos los requerimientos. */
    public static Long ownerLimit(User user) {
        return user.getRole() == Role.USER ? user.getId() : null;
    }

    public static boolean canSee(Requirement requirement, User user) {
        Long owner = ownerLimit(user);
        return owner == null || requirement.getCreatedBy().getId().equals(owner);
    }

    /** Corta con "acceso denegado" si la persona no puede ver ese requerimiento. */
    public static void require(Requirement requirement, User user) {
        if (!canSee(requirement, user)) {
            throw new AccessDeniedException("Solo puedes ver los requerimientos que registraste");
        }
    }

    /** true si la persona es de la gerencia o del equipo técnico. */
    public static boolean isTeam(User user) {
        return user.getRole() != Role.USER;
    }
}
