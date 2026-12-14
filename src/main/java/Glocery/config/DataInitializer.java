package Glocery.config;

import Glocery.model.User;
import Glocery.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final String ADMIN_USERNAME = "admin";
    private static final String ADMIN_PASSWORD = "Admin@123";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (userRepository.countByRoleIgnoreCase("ADMIN") > 0) {
            return;
        }

        User admin = userRepository.findByUsername(ADMIN_USERNAME).orElseGet(User::new);
        admin.setFullName("System Administrator");
        admin.setUsername(ADMIN_USERNAME);
        if (admin.getEmail() == null || admin.getEmail().isBlank()) {
            admin.setEmail("admin@glocery.local");
        }
        admin.setPassword(passwordEncoder.encode(ADMIN_PASSWORD));
        admin.setRole("ADMIN");
        admin.setStatus("ACTIVE");
        if (admin.getCreatedAt() == null) {
            admin.setCreatedAt(LocalDateTime.now());
        }
        userRepository.save(admin);
    }
}
