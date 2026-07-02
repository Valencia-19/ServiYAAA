package com.upeu.user.repository;

import com.upeu.user.entity.ClientePreferencia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ClientePreferenciaRepository extends JpaRepository<ClientePreferencia, Long> {
    Optional<ClientePreferencia> findByClienteId(Long clienteId);
}
