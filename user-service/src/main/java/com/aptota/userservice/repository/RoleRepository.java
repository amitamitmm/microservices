package com.aptota.userservice.repository;

import com.aptota.userservice.entity.Role;
import com.aptota.userservice.enums.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.Set;

@Repository
public interface RoleRepository extends JpaRepository<Role, Long> {

    // find single role by enum value
    Optional<Role> findByUserRole(UserRole userRole);

    // find multiple roles at once — useful for assigning multiple roles
    Set<Role> findByUserRoleIn(Set<UserRole> userRoles);

    // check if role exists
    boolean existsByUserRole(UserRole userRole);
}