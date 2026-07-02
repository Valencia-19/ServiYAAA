package com.upeu.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "cliente_tecnicos_favoritos", uniqueConstraints =
        @UniqueConstraint(name = "uq_cliente_tecnico_favorito", columnNames = {"cliente_id", "tecnico_id"}))
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClienteTecnicoFavorito {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @Column(name = "tecnico_id", nullable = false)
    private Long tecnicoId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
