
package com.krikbuzz.config;

import com.krikbuzz.entity.AppUser;
import com.krikbuzz.entity.UserRole;
import com.krikbuzz.repository.AppUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdminBootstrap implements CommandLineRunner {

    private static final Logger log =
            LoggerFactory.getLogger(AdminBootstrap.class);

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;

    public AdminBootstrap(
            AppUserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.email:}") String adminEmail,
            @Value("${app.admin.password:}") String adminPassword
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }
    @Override
    @Transactional
    public void run(String... args) {
        if (adminEmail == null || adminEmail.isBlank()
                || adminPassword == null || adminPassword.isBlank()) {
            log.warn("No bootstrap admin configured.");
            return;
        }

        if (adminPassword.length() < 12 || adminPassword.length() > 72) {
            throw new IllegalStateException(
                    "ADMIN_PASSWORD must contain between 12 and 72 characters."
            );
        }

        String email = adminEmail.trim().toLowerCase();

        AppUser admin = userRepository.findByEmailIgnoreCase(email)
                .orElseGet(() -> {
                    AppUser newAdmin = new AppUser();
                    newAdmin.setEmail(email);
                    newAdmin.setRole(UserRole.ADMIN);
                    return newAdmin;
                });
        if (admin.getRole() != UserRole.ADMIN) {
            throw new IllegalStateException(
                    "Configured ADMIN_EMAIL belongs to a non-admin account."
            );
        }
        admin.setPassword(passwordEncoder.encode(adminPassword));
        userRepository.save(admin);

        log.info("Bootstrap admin credentials synchronized for configured ADMIN_EMAIL.");
    }
}