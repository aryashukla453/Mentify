package com.mentify.config;

import com.mentify.entity.User;
import com.mentify.entity.enums.RoleName;
import com.mentify.repository.RoleRepository;
import com.mentify.repository.UserRepository;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates the first ADMIN account only when MENTIFY_ADMIN_EMAIL and MENTIFY_ADMIN_PASSWORD are both set.
 * Nothing is hardcoded, an existing account is never modified, and the password is never logged.
 */
@Component
@Order(3)
public class AdminSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

    private final MentifyProperties properties;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminSeeder(MentifyProperties properties, UserRepository userRepository,
                       RoleRepository roleRepository, PasswordEncoder passwordEncoder) {
        this.properties = properties;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        String email = properties.admin().email();
        String password = properties.admin().password();
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            log.info("Admin seeding skipped (MENTIFY_ADMIN_EMAIL / MENTIFY_ADMIN_PASSWORD not set)");
            return;
        }
        if (password.length() < 8) {
            log.warn("Admin seeding skipped: MENTIFY_ADMIN_PASSWORD must be at least 8 characters");
            return;
        }
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(normalized)) {
            log.info("Admin seeding skipped: an account with the configured email already exists");
            return;
        }
        var adminRole = roleRepository.findByName(RoleName.ROLE_ADMIN)
                .orElseThrow(() -> new IllegalStateException("ROLE_ADMIN is not seeded"));
        userRepository.save(new User(normalized, passwordEncoder.encode(password), "Administrator", adminRole));
        log.info("Admin account created for {}", normalized);
    }
}
