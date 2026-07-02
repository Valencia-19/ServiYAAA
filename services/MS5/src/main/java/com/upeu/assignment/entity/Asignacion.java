package com.upeu.assignment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "asignaciones")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Asignacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "solicitud_id", nullable = false, unique = true)
    private Long solicitudId;

    @Column(name = "tecnico_id", nullable = false)
    private Long tecnicoId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "oferta_id")
    private AsignacionOferta oferta;

    @Column(name = "estado", nullable = false, length = 30)
    private String estado;

    @Column(name = "distancia_km_aceptada", columnDefinition = "DECIMAL(10,2)")
    private Double distanciaKmAceptada;

    @Column(name = "calificacion_tecnico_snapshot", columnDefinition = "DECIMAL(10,2)")
    private Double calificacionTecnicoSnapshot;

    @Column(name = "fecha_asignacion", nullable = false, updatable = false)
    private Instant fechaAsignacion;

    @Column(name = "fecha_programada_snapshot")
    private Instant fechaProgramadaSnapshot;

    @Column(name = "fecha_cancelacion")
    private Instant fechaCancelacion;

    @Column(name = "motivo_cancelacion")
    private String motivoCancelacion;
}
