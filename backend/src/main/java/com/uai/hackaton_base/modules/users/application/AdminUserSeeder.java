package com.uai.hackaton_base.modules.users.application;

import org.springframework.core.annotation.Order;
import com.uai.hackaton_base.modules.users.domain.Role;
import com.uai.hackaton_base.modules.users.domain.User;
import com.uai.hackaton_base.modules.users.infrastructure.UserRepository;
import com.uai.hackaton_base.shared.validation.PhoneNumbers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Al arrancar, si todavía no existe ningún administrador, crea uno
 * con los datos de application.properties (app.admin.*).
 * Así siempre hay una cuenta con la que entrar la primera vez.
 */
@Slf4j
@Component
@Order(0) // antes que lo demás que se prepara al arrancar: los otros pasos necesitan que exista un usuario
@RequiredArgsConstructor
public class AdminUserSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.name:Administrador}")
    private String adminName;

    @Value("${app.admin.email:admin@hackaton.com}")
    private String adminEmail;

    @Value("${app.admin.password:admin123}")
    private String adminPassword;

    /** Número de WhatsApp del administrador inicial (opcional). */
    @Value("${app.admin.phone:}")
    private String adminPhone;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.countByRoleAndActiveTrue(Role.ADMIN) > 0) {
            return;
        }
        String email = adminEmail.trim().toLowerCase();
        User admin = userRepository.findByEmail(email).orElseGet(User::new);
        admin.setName(adminName);
        admin.setEmail(email);
        admin.setPhone(configuredPhone());
        admin.setPassword(passwordEncoder.encode(adminPassword));
        admin.setRole(Role.ADMIN);
        admin.setActive(true);
        userRepository.save(admin);
        log.info("Administrador inicial listo: {} (cambia su contraseña desde 'Mi perfil')", email);
    }

    private String configuredPhone() {
        if (!PhoneNumbers.isValid(adminPhone)) {
            throw new IllegalStateException("ADMIN_PHONE no es un número válido. " + PhoneNumbers.FORMAT_MESSAGE);
        }
        return PhoneNumbers.normalize(adminPhone);
    }
}
