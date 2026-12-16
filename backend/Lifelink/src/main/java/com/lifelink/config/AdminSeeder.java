package com.lifelink.config;

import com.lifelink.entity.*;
import com.lifelink.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class AdminSeeder implements CommandLineRunner {
    private final UserRepository users;
    private final PasswordEncoder encoder;

    @Value("${lifelink.admin.email:admin@lifelink.local}")
    private String email;
    @Value("${lifelink.admin.password:}")
    private String password;

    @Override
    public void run(String... args) {
        if (password == null || password.length() < 8) {
            log.warn("ADMIN_PASSWORD is not set (or shorter than 8 characters): no administrator account was created.");
            return;
        }
        String e = email.trim().toLowerCase();
        if (users.existsByEmail(e)) return;
        User admin = new User();
        admin.setFullName("LifeLink Administrator");
        admin.setEmail(e);
        admin.setPasswordHash(encoder.encode(password));
        admin.setRole(Role.ADMIN);
        users.save(admin);
        log.info("Administrator account created for {}", e);
    }
}
