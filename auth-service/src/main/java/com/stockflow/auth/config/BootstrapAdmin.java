package com.stockflow.auth.config;

import com.stockflow.auth.entity.AppUser;
import com.stockflow.auth.entity.Role;
import com.stockflow.auth.repository.AppUserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class BootstrapAdmin implements ApplicationRunner {
    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String name;
    private final String email;
    private final String password;

    public BootstrapAdmin(AppUserRepository userRepository,
                          PasswordEncoder passwordEncoder,
                          @Value("${stockflow.bootstrap-admin.name:}") String name,
                          @Value("${stockflow.bootstrap-admin.email:}") String email,
                          @Value("${stockflow.bootstrap-admin.password:}") String password) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.name = name;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank() && password.isBlank()) {
            return;
        }
        if (name.isBlank() || email.isBlank() || password.length() < 12) {
            throw new IllegalStateException("To bootstrap an admin, set its name, email and a password of at least 12 characters.");
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(normalizedEmail)) {
            return;
        }

        userRepository.save(new AppUser(name.trim(), normalizedEmail, passwordEncoder.encode(password), Role.ADMIN));
    }
}
