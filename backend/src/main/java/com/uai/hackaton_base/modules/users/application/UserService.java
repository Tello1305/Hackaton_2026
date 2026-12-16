package com.uai.hackaton_base.modules.users.application;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import com.uai.hackaton_base.modules.users.application.dto.PasswordResetRequest;
import com.uai.hackaton_base.modules.users.application.dto.UserCreateRequest;
import com.uai.hackaton_base.modules.users.application.dto.UserResponse;
import com.uai.hackaton_base.modules.users.application.dto.UserUpdateRequest;
import com.uai.hackaton_base.modules.users.domain.Role;
import com.uai.hackaton_base.modules.users.domain.User;
import com.uai.hackaton_base.modules.users.infrastructure.UserRepository;
import com.uai.hackaton_base.shared.exception.BadRequestException;
import com.uai.hackaton_base.shared.exception.ResourceNotFoundException;
import com.uai.hackaton_base.shared.validation.PhoneNumbers;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Optional;

/**
 * Administración de usuarios (solo ADMIN, ver UserController).
 * Reglas que protege:
 *  - el email es único, y el número de WhatsApp también;
 *  - un administrador no puede desactivarse, degradarse ni eliminarse a sí mismo;
 *  - el sistema nunca se queda sin un administrador activo.
 */
@Service
@RequiredArgsConstructor
public class UserService {

    public static final String PHONE_TAKEN = "Ya existe una cuenta con ese número de WhatsApp";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher events;
    private final UserLookupCache userLookupCache;

    @Transactional(readOnly = true)
    public Page<UserResponse> search(String search, Role role, Pageable pageable) {
        String text = StringUtils.hasText(search) ? search.trim().toLowerCase() : "";
        List<Role> roles = role != null ? List.of(role) : List.of(Role.values());
        return userRepository.search("%" + text + "%", roles, pageable).map(UserResponse::from);
    }

    @Transactional(readOnly = true)
    public UserResponse findById(Long id) {
        return UserResponse.from(getOrThrow(id));
    }

    /**
     * Para el bot de WhatsApp: quién escribe desde este número.
     * Recibe el remitente tal como lo entrega WhatsApp ("51987654321", "whatsapp:+51987654321", "51987654321@c.us").
     * Devuelve vacío si nadie tiene ese número o si su cuenta está desactivada.
     */
    @Transactional(readOnly = true)
    public Optional<User> findByPhone(String sender) {
        return Optional.ofNullable(PhoneNumbers.fromWhatsApp(sender))
                .flatMap(userRepository::findByPhone)
                .filter(User::isActive);
    }

    @Transactional
    public UserResponse create(UserCreateRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new BadRequestException("Ya existe una cuenta registrada con ese email");
        }
        String phone = PhoneNumbers.normalize(request.phone());
        if (phone != null && userRepository.existsByPhone(phone)) {
            throw new BadRequestException(PHONE_TAKEN);
        }
        User user = User.builder()
                .name(request.name().trim())
                .email(email)
                .phone(phone)
                .password(passwordEncoder.encode(request.password()))
                .role(request.role())
                .active(true)
                .build();
        User saved = userRepository.saveAndFlush(user);
        events.publishEvent(new UserCreatedEvent(saved.getId()));
        return UserResponse.from(saved);
    }

    @Transactional
    public UserResponse update(Long id, UserUpdateRequest request, User currentUser) {
        User user = getOrThrow(id);
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmailAndIdNot(email, id)) {
            throw new BadRequestException("Ya existe una cuenta registrada con ese email");
        }
        String phone = PhoneNumbers.normalize(request.phone());
        if (phone != null && userRepository.existsByPhoneAndIdNot(phone, id)) {
            throw new BadRequestException(PHONE_TAKEN);
        }

        boolean losesAdminAccess = user.getRole() == Role.ADMIN && user.isActive()
                && (request.role() != Role.ADMIN || !request.active());
        if (losesAdminAccess) {
            if (user.getId().equals(currentUser.getId())) {
                throw new BadRequestException("No puedes quitarte a ti mismo el acceso de administrador");
            }
            ensureAnotherActiveAdminExists();
        }

        String previousEmail = user.getEmail();
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPhone(phone);
        user.setRole(request.role());
        user.setActive(request.active());
        UserResponse saved = UserResponse.from(userRepository.saveAndFlush(user));
        // Un cambio de rol o de estado vale desde la siguiente petición de esa persona
        userLookupCache.forget(previousEmail);
        userLookupCache.forget(email);
        return saved;
    }

    @Transactional
    public void resetPassword(Long id, PasswordResetRequest request) {
        User user = getOrThrow(id);
        user.setPassword(passwordEncoder.encode(request.password()));
        userRepository.save(user);
        userLookupCache.forget(user.getEmail());
    }

    @Transactional
    public void delete(Long id, User currentUser) {
        User user = getOrThrow(id);
        if (user.getId().equals(currentUser.getId())) {
            throw new BadRequestException("No puedes eliminar tu propia cuenta");
        }
        if (user.getRole() == Role.ADMIN && user.isActive()) {
            ensureAnotherActiveAdminExists();
        }
        // Antes de borrar, los demás módulos sueltan lo que ata a la cuenta (su lugar en los proyectos)
        events.publishEvent(new UserDeletingEvent(user.getId()));
        try {
            userRepository.delete(user);
            userRepository.flush();
            userLookupCache.forget(user.getEmail());
        } catch (DataIntegrityViolationException ex) {
            // Lo que registró (requerimientos, avances, riesgos, reportes) lleva su nombre: no se puede quedar sin autor
            throw new BadRequestException(
                    "Esta persona ya registró requerimientos, avances, riesgos o reportes. Elimina primero lo que registró, o desactiva su cuenta.");
        }
    }

    private void ensureAnotherActiveAdminExists() {
        if (userRepository.countByRoleAndActiveTrue(Role.ADMIN) <= 1) {
            throw new BadRequestException("Debe quedar al menos un administrador activo");
        }
    }

    private User getOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario", id));
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }
}
