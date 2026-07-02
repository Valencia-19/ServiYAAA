package com.upeu.auth.repository;

import com.upeu.auth.entity.AuthUserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface AuthUserRoleRepository extends JpaRepository<AuthUserRole, Long> {
    List<AuthUserRole> findByAuthUser_IdOrderByAssignedAtAsc(Long authUserId);

    boolean existsByAuthUser_IdAndRole_Codigo(Long authUserId, String roleCodigo);

    Optional<AuthUserRole> findByAuthUser_IdAndRole_Codigo(Long authUserId, String roleCodigo);

    @Query("select aur.authUser from AuthUserRole aur where aur.role.codigo = :codigo order by aur.authUser.createdAt desc")
    List<com.upeu.auth.entity.AuthUser> findUsersByRoleCodigo(String codigo);
}
