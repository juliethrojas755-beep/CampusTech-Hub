package com.campustech.hub.config;

import com.campustech.hub.model.Role;
import com.campustech.hub.model.User;
import com.campustech.hub.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Crea el administrador inicial al arrancar si todavía no existe.
 * Es la única forma de tener un usuario sin pasar por POST /api/users.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger registro = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminNombre;
    private final String adminEmail;
    private final String adminPassword;

    public DataInitializer(UserRepository userRepository,
                           PasswordEncoder passwordEncoder,
                           @Value("${app.admin.name}") String adminNombre,
                           @Value("${app.admin.email}") String adminEmail,
                           @Value("${app.admin.password}") String adminPassword) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminNombre = adminNombre;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(String... args) {
        String email = adminEmail.strip().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(email)) {
            return;
        }

        User administrador = new User(
                adminNombre.strip(),
                email,
                passwordEncoder.encode(adminPassword),
                Role.ADMIN);
        userRepository.save(administrador);

        // Nunca se registra la contraseña
        registro.info("Administrador inicial creado con el correo {}", email);
    }
}
