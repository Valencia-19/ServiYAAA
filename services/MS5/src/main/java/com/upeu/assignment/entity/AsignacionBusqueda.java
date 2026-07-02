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
@Table(name = "asignacion_busquedas")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AsignacionBusqueda {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "solicitud_id", nullable = false)
    private Long solicitudId;

    @Column(name = "categoria_codigo", nullable = false, length = 80)
    private String categoriaCodigo;

    @Column(name = "servicio_codigo", nullable = false, length = 80)
    private String servicioCodigo;

    @Column(nullable = false, columnDefinition = "DECIMAL(10,7)")
    private Double lat;

    @Column(nullable = false, columnDefinition = "DECIMAL(10,7)")
    private Double lng;

    @Column(name = "radio_actual_km", nullable = false, columnDefinition = "DECIMAL(10,2)")
    private Double radioActualKm;

    @Column(nullable = false)
    private Integer intentos;

    @Column(name = "total_candidatos", nullable = false)
    private Integer totalCandidatos;

    @Column(name = "started_at", nullable = false, updatable = false)
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;
}
