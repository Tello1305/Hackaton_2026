package com.uai.hackaton_base.modules.auth.application;

import com.uai.hackaton_base.modules.users.application.UserLookupCache;
import com.uai.hackaton_base.modules.users.application.UserCreatedEvent;
import org.springframework.context.ApplicationEventPublisher;
import com.uai.hackaton_base.modules.auth.application.dto.AuthResponse;
import com.uai.hackaton_base.modules.auth.application.dto.ChangePasswordRequest;
import com.uai.hackaton_base.modules.auth.application.dto.LoginRequest;
import com.uai.hackaton_base.modules.auth.application.dto.RegisterRequest;
import com.uai.hackaton_base.modules.auth.application.dto.UpdateProfileRequest;
import com.uai.hackaton_base.modules.users.application.UserService;
import com.uai.hackaton_base.modules.users.domain.Role;
import com.uai.hackaton_base.modules.users.domain.User;
import com.uai.hackaton_base.modules.users.infrastructure.UserRepository;
import com.uai.hackaton_base.shared.exception.BadRequestException;
import com.uai.hackaton_base.shared.exception.ResourceNotFoundException;
import com.uai.hackaton_base.shared.security.JwtService;
import com.uai.hackaton_base.shared.validation.PhoneNumbers;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso de la sesión: registrarse, iniciar sesión y gestionar la cuenta propia.
 * (La administración de OTROS usuarios está en modules/users.)
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher events;
    private final UserLookupCache userLookupCache;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    /** Registro público: siempre crea una cuenta con rol USER. */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new BadRequestException("Ya existe una cuenta registrada con ese email");
        }

        User user = User.builder()
                .name(request.name().trim())
                .email(email)
                .password(passwordEncoder.encode(request.password()))
                .role(Role.USER)
                .build();

        User saved = userRepository.saveAndFlush(user);
        events.publishEvent(new UserCreatedEvent(saved.getId()));
        return new AuthResponse(jwtService.generateToken(saved), AuthResponse.UserSummary.from(saved));
    }

    /** Valida email y contraseña (y que la cuenta esté activa) y entrega un token. */
    public AuthResponse login(LoginRequest request) {
        String email = normalizeEmail(request.email());
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.password())
        );

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("Credenciales inválidas"));
        return new AuthResponse(jwtService.generateToken(user), AuthResponse.UserSummary.from(user));
    }

    @Transactional
    public AuthResponse.UserSummary updateProfile(Long userId, UpdateProfileRequest request) {
        User user = getOrThrow(userId);
        String phone = PhoneNumbers.normalize(request.phone());
        if (phone != null && userRepository.existsByPhoneAndIdNot(phone, userId)) {
            throw new BadRequestException(UserService.PHONE_TAKEN);
        }
        user.setName(request.name().trim());
        user.setPhone(phone);
        AuthResponse.UserSummary saved = AuthResponse.UserSummary.from(userRepository.save(user));
        userLookupCache.forget(user.getEmail());
        return saved;
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = getOrThrow(userId);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new BadRequestException("La contraseña actual no es correcta");
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        userLookupCache.forget(user.getEmail());
    }

    private User getOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario", id));
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }
}
