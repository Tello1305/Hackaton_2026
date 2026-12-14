package com.uai.hackaton_base.modules.users.application;

import com.uai.hackaton_base.modules.users.application.dto.PasswordResetRequest;
import com.uai.hackaton_base.modules.users.application.dto.UserCreateRequest;
import com.uai.hackaton_base.modules.users.application.dto.UserResponse;
import com.uai.hackaton_base.modules.users.application.dto.UserUpdateRequest;
import com.uai.hackaton_base.modules.users.domain.Role;
import com.uai.hackaton_base.modules.users.domain.User;
import com.uai.hackaton_base.modules.users.infrastructure.UserRepository;
import com.uai.hackaton_base.shared.exception.BadRequestException;
import com.uai.hackaton_base.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * Administración de usuarios (solo ADMIN, ver UserController).
 * Reglas que protege:
 *  - el email es único;
 *  - un administrador no puede desactivarse, degradarse ni eliminarse a sí mismo;
 *  - el sistema nunca se queda sin un administrador activo.
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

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

    @Transactional
    public UserResponse create(UserCreateRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new BadRequestException("Ya existe una cuenta registrada con ese email");
        }
        User user = User.builder()
                .name(request.name().trim())
                .email(email)
                .password(passwordEncoder.encode(request.password()))
                .role(request.role())
                .active(true)
                .build();
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public UserResponse update(Long id, UserUpdateRequest request, User currentUser) {
        User user = getOrThrow(id);
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmailAndIdNot(email, id)) {
            throw new BadRequestException("Ya existe una cuenta registrada con ese email");
        }

        boolean losesAdminAccess = user.getRole() == Role.ADMIN && user.isActive()
                && (request.role() != Role.ADMIN || !request.active());
        if (losesAdminAccess) {
            if (user.getId().equals(currentUser.getId())) {
                throw new BadRequestException("No puedes quitarte a ti mismo el acceso de administrador");
            }
            ensureAnotherActiveAdminExists();
        }

        user.setName(request.name().trim());
        user.setEmail(email);
        user.setRole(request.role());
        user.setActive(request.active());
        return UserResponse.from(userRepository.saveAndFlush(user));
    }

    @Transactional
    public void resetPassword(Long id, PasswordResetRequest request) {
        User user = getOrThrow(id);
        user.setPassword(passwordEncoder.encode(request.password()));
        userRepository.save(user);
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
        userRepository.delete(user);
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
