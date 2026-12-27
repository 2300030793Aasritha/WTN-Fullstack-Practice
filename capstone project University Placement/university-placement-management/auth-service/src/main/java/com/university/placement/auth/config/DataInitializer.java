package com.university.placement.auth.config;

import com.university.placement.auth.entity.Role;
import com.university.placement.auth.entity.User;
import com.university.placement.auth.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (!userRepository.existsByEmailIgnoreCase("officer@university.edu")) {
            User officer = new User();
            officer.setFullName("Dr. Meera Nair");
            officer.setEmail("officer@university.edu");
            officer.setPasswordHash(passwordEncoder.encode("Password@123"));
            officer.setRole(Role.OFFICER);
            officer.setPhone("9876500001");
            officer.setActive(true);
            userRepository.save(officer);
        }
    }
}
