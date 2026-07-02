package com.upeu.auth.repository;

import com.upeu.auth.entity.AuthUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;

public interface AuthUserRepository extends JpaRepository<AuthUser, Long> {
    Optional<AuthUser> findByEmail(String email);
    boolean existsByEmail(String email);
    Optional<AuthUser> findFirstByRoleIgnoreCaseAndEnabledTrueOrderByIdAsc(String role);
    List<AuthUser> findByRoleIgnoreCaseAndEnabledTrueOrderByIdAsc(String role);
}
