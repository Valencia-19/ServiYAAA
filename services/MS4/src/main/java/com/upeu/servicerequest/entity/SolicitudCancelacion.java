package com.upeu.servicerequest.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "solicitud_cancelaciones")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SolicitudCancelacion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "solicitud_id", nullable = false, unique = true)
    private SolicitudServicio solicitud;

    @Column(nullable = false, length = 255)
    private String motivo;

    @Column(name = "cancelado_por_tipo", nullable = false, length = 30)
    private String canceladoPorTipo;

    @Column(name = "cancelado_por_id")
    private Long canceladoPorId;

    @Column(precision = 12, scale = 2)
    private java.math.BigDecimal penalidad;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
