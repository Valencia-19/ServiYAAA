package com.upeu.user.repository;

import com.upeu.user.entity.ClienteDireccion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ClienteDireccionRepository extends JpaRepository<ClienteDireccion, Long> {
    List<ClienteDireccion> findByClienteIdOrderByEsPrincipalDescIdAsc(Long clienteId);

    Optional<ClienteDireccion> findByIdAndClienteId(Long id, Long clienteId);
}
