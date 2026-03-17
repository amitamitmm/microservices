package com.aptota.userservice.service.impl;

import com.aptota.userservice.entity.Role;
import com.aptota.userservice.enums.UserRole;
import com.aptota.userservice.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class RoleService {

    private final RoleRepository roleRepository;

    // assign single role to user
    public Role getRoleOrThrow(UserRole userRole) {
        return roleRepository.findByUserRole(userRole)
                .orElseThrow(() -> new RuntimeException("Role not found: " + userRole));
    }

    // assign multiple roles to user
    public Set<Role> getRoles(Set<UserRole> userRoles) {
        return roleRepository.findByUserRoleIn(userRoles);
    }
}