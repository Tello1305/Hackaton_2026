package com.uai.hackaton_base.service;

import com.uai.hackaton_base.dto.auth.AuthResponse;
import com.uai.hackaton_base.dto.auth.LoginRequest;
import com.uai.hackaton_base.dto.auth.RegisterRequest;
import com.uai.hackaton_base.entity.Role;
import com.uai.hackaton_base.entity.User;
import com.uai.hackaton_base.exception.BadRequestException;
import com.uai.hackaton_base.repository.UserRepository;
import com.uai.hackaton_base.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new BadRequestException("Ya existe una cuenta registrada con ese email");
        }

        User user = User.builder()
                .name(request.name().trim())
                .email(normalizedEmail)
                .password(passwordEncoder.encode(request.password()))
                .role(Role.USER)
                .build();

        User saved = userRepository.save(user);
        String token = jwtService.generateToken(saved);
        return new AuthResponse(token, AuthResponse.UserSummary.from(saved));
    }

    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
        );

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new BadRequestException("Credenciales inválidas"));
        String token = jwtService.generateToken(user);
        return new AuthResponse(token, AuthResponse.UserSummary.from(user));
    }
}
