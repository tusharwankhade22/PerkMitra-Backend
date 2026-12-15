package com.perkmitra.service;

import com.perkmitra.entity.User;
import com.perkmitra.repository.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
@ConditionalOnProperty(prefix = "perkmitra.bootstrap-admin", name = "enabled", havingValue = "true")
public class SuperAdminBootstrapRunner implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${perkmitra.bootstrap-admin.full-name:}")
    private String fullName;

    @Value("${perkmitra.bootstrap-admin.email:}")
    private String email;

    @Value("${perkmitra.bootstrap-admin.password:}")
    private String password;

    public SuperAdminBootstrapRunner(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {

        if (userRepository.existsByPlatformRole("PLATFORM_ADMIN")) {
            System.out.println("Super Admin already exists. Bootstrap skipped.");
            return;
        }

        validateConfiguration();

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new IllegalStateException("Bootstrap email already belongs to another user.");
        }

        String hashedPassword = passwordEncoder.encode(password);

        User admin = User.createPlatformAdmin(fullName.trim(), normalizedEmail, hashedPassword);
        userRepository.save(admin);
        System.out.println("Initial Super Admin created successfully.");
    }

    private void validateConfiguration() {

        if (fullName == null || fullName.isBlank()) {
            throw new IllegalStateException("Super Admin full name is missing.");
        }

        if (email == null || email.isBlank() || !email.trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalStateException("A valid Super Admin email is required.");
        }

        if (password == null || password.length() < 12) {
            throw new IllegalStateException("Super Admin password must contain at least 12 characters.");
        }
    }
}