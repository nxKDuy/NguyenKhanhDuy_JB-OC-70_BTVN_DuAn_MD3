package com.example.coursems.config;

import com.example.coursems.entity.User;
import com.example.coursems.entity.enums.Role;
import com.example.coursems.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        if (userRepository.count() == 0) {
            log.info("Database is empty. Initializing default users...");

            // Create Admin
            User admin = User.builder()
                    .username("admin")
                    .passwordHash(passwordEncoder.encode("admin123"))
                    .email("admin@coursems.com")
                    .fullName("System Administrator")
                    .role(Role.ADMIN)
                    .isActive(true)
                    .build();
            userRepository.save(admin);
            log.info("Created default Admin: username='admin', password='admin123'");

            // Create Teacher
            User teacher = User.builder()
                    .username("teacher")
                    .passwordHash(passwordEncoder.encode("teacher123"))
                    .email("teacher@coursems.com")
                    .fullName("John Doe")
                    .role(Role.TEACHER)
                    .isActive(true)
                    .build();
            userRepository.save(teacher);
            log.info("Created default Teacher: username='teacher', password='teacher123'");

            // Create Student
            User student = User.builder()
                    .username("student")
                    .passwordHash(passwordEncoder.encode("student123"))
                    .email("student@coursems.com")
                    .fullName("Jane Smith")
                    .role(Role.STUDENT)
                    .isActive(true)
                    .build();
            userRepository.save(student);
            log.info("Created default Student: username='student', password='student123'");
        } else {
            log.info("Database already contains users. Skipping initialization.");
        }
    }
}
