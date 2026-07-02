package com.upeu.user.repository;

import com.upeu.user.entity.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {
    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    boolean existsByAuthUserId(Long authUserId);

    boolean existsByAuthUserIdAndIdNot(Long authUserId, Long id);

    java.util.Optional<Cliente> findByAuthUserId(Long authUserId);
}
