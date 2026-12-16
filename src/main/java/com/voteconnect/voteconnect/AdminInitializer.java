
package com.voteconnect.voteconnect;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminInitializer implements CommandLineRunner {

    private static final Logger logger =
            LoggerFactory.getLogger(AdminInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${ADMIN_EMAIL:}")
    private String adminEmail;

    @Value("${ADMIN_PASSWORD:}")
    private String adminPassword;

    public AdminInitializer(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {

        if (adminEmail == null || adminEmail.isBlank()
                || adminPassword == null || adminPassword.isBlank()) {
            logger.warn("ADMIN credentials are not configured.");
            return;
        }

        String email = adminEmail.trim().toLowerCase();

        if (adminPassword.length() < 12) {
            throw new IllegalStateException(
                    "ADMIN password must contain at least 12 characters."
            );
        }

        User existingUser = userRepository.findByEmail(email).orElse(null);

        if (existingUser != null) {

            if ("ADMIN".equals(existingUser.getRole())) {
                logger.info("ADMIN account already exists.");
            } else {
                logger.error(
                        "ADMIN email already belongs to a non-admin account. "
                                + "No role changes were made."
                );
            }

            return;
        }

        User admin = new User();

        admin.setFullName("VoteConnect Administrator");
        admin.setEmail(email);
        admin.setPassword(passwordEncoder.encode(adminPassword));
        admin.setRole("ADMIN");

        userRepository.save(admin);

        logger.info("ADMIN account created successfully.");
    }
}
