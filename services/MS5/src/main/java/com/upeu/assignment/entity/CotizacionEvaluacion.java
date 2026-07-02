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
@Table(name = "cotizacion_evaluaciones")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CotizacionEvaluacion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "solicitud_id", nullable = false)
    private Long solicitudId;
    @Column(name = "tecnico_id", nullable = false)
    private Long tecnicoId;
    @Column(nullable = false, length = 20)
    private String tipo;
    @Column(nullable = false, length = 30)
    private String estado;
    @Column(name = "enviada_at", nullable = false)
    private Instant enviadaAt;
    @Column(name = "respondida_at")
    private Instant respondidaAt;
}
