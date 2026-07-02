package com.upeu.assignment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "tecnico_reportes")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TecnicoReporte {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "solicitud_id", nullable = false)
    private Long solicitudId;
    @Column(name = "tecnico_id", nullable = false)
    private Long tecnicoId;
    @Column(name = "cliente_auth_user_id", nullable = false)
    private Long clienteAuthUserId;
    @Column(nullable = false, length = 1000)
    private String motivo;
    @Column(nullable = false, length = 30)
    private String estado;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "resolved_at")
    private Instant resolvedAt;
    @Column(name = "resolved_by_auth_user_id")
    private Long resolvedByAuthUserId;
}
