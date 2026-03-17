package com.aptota.userservice.utility;

import com.aptota.userservice.entity.Role;
import com.aptota.userservice.enums.UserRole;
import com.aptota.userservice.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;


@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private final RoleRepository roleRepository;

    @Override
    public void run(ApplicationArguments args) {
        for (UserRole userRole : UserRole.values()) {
            if (!roleRepository.existsByUserRole(userRole)) {
                roleRepository.save(
                    Role.builder()
                        .userRole(userRole)
                        .build()
                );
            }
        }
    }
}