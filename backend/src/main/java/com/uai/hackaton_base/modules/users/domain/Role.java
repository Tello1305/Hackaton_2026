package com.uai.hackaton_base.modules.users.domain;

/**
 * Roles del sistema, de mayor a menor privilegio.
 * Para agregar uno nuevo: añádelo aquí y en el frontend (src/features/auth/types.ts).
 */
public enum Role {
    /** Administra usuarios y tiene acceso a todo. */
    ADMIN,
    /** Rol intermedio: ve y gestiona la operación, pero no administra usuarios. */
    SUPERVISOR,
    /** Usuario estándar. Es el rol que recibe quien se registra por su cuenta. */
    USER
}
