package com.streamhub.user.config;

import com.streamhub.user.enums.Role;
import com.streamhub.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Chicken-and-egg problem: only an admin can make someone an admin, so who makes the first one?
 * Answer: set ADMIN_EMAIL (e.g. in .env) to an account you've registered. On startup this promotes it.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {

    private final UserRepository userRepository;

    @Value("${streamhub.admin.bootstrap-email:}")
    private String bootstrapEmail;

    @Override
    public void run(ApplicationArguments args) {
        if (bootstrapEmail == null || bootstrapEmail.isBlank()) {
            return;
        }
        userRepository.findByEmail(bootstrapEmail.trim()).ifPresentOrElse(user -> {
            if (user.getRole() != Role.ADMIN || !user.isEnabled()) {
                user.setRole(Role.ADMIN);
                user.setEnabled(true);
                userRepository.save(user);
                log.info("Promoted {} to ADMIN (streamhub.admin.bootstrap-email)", user.getEmail());
            }
        }, () -> log.warn("streamhub.admin.bootstrap-email is {}, but no user has that email yet. Register it, then restart.",
                bootstrapEmail));
    }
}
