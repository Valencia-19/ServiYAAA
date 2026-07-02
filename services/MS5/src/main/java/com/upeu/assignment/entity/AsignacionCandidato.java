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
@Table(name = "asignacion_candidatos")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AsignacionCandidato {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "busqueda_id", nullable = false)
    private AsignacionBusqueda busqueda;

    @Column(name = "tecnico_id", nullable = false)
    private Long tecnicoId;

    @Column(name = "distancia_km", nullable = false, columnDefinition = "DECIMAL(10,2)")
    private Double distanciaKm;

    @Column(name = "score_total", nullable = false, columnDefinition = "DECIMAL(10,2)")
    private Double scoreTotal;

    @Column(nullable = false, length = 30)
    private String estado;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
