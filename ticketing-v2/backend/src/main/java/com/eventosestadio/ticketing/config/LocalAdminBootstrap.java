package com.eventosestadio.ticketing.config;

import com.eventosestadio.ticketing.auth.UserAccount;
import com.eventosestadio.ticketing.auth.UserAccountRepository;
import com.eventosestadio.ticketing.auth.UserRole;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@Profile({"local", "demo"})
public class LocalAdminBootstrap {

    @Bean
    public ApplicationRunner createInitialAdmin(
            UserAccountRepository userAccountRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.bootstrap-admin.username:}") String username,
            @Value("${app.bootstrap-admin.password:}") String password) {
        return args -> {
            if (username.isBlank() || password.length() < 12) {
                throw new IllegalStateException(
                        "Set BOOTSTRAP_ADMIN_USERNAME and a BOOTSTRAP_ADMIN_PASSWORD of at least 12 characters.");
            }
            if (userAccountRepository.findByUsername(username).isEmpty()) {
                userAccountRepository.save(new UserAccount(
                        username, passwordEncoder.encode(password), UserRole.ADMIN));
            }
        };
    }
}
