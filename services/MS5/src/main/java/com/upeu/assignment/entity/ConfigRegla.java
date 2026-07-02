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
@Table(name = "config_reglas")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConfigRegla {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nombre", nullable = false, length = 80)
    private String nombre;

    @Column(name = "categoria_codigo", length = 80)
    private String categoriaCodigo;

    @Column(name = "radio_inicial_km", nullable = false, columnDefinition = "DECIMAL(10,2)")
    private Double radioInicialKm;

    @Column(name = "radio_maximo_km", nullable = false, columnDefinition = "DECIMAL(10,2)")
    private Double radioMaximoKm;

    @Column(name = "max_candidatos", nullable = false)
    private Integer maxCandidatos;

    @Column(name = "timeout_alerta_segundos", nullable = false)
    private Integer timeoutAlertaSegundos;

    @Column(name = "activo", nullable = false)
    private Boolean activo;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;
}
