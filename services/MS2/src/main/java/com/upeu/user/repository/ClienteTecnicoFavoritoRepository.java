package com.upeu.user.repository;

import com.upeu.user.entity.ClienteTecnicoFavorito;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ClienteTecnicoFavoritoRepository extends JpaRepository<ClienteTecnicoFavorito, Long> {
    List<ClienteTecnicoFavorito> findByClienteAuthUserIdOrderByCreatedAtDesc(Long authUserId);

    Optional<ClienteTecnicoFavorito> findByClienteAuthUserIdAndTecnicoId(Long authUserId, Long tecnicoId);
}
