package com.upeu.technician.entity;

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
import lombok.Setter;

import java.time.Instant;
import java.math.BigDecimal;

@Entity
@Table(
        name = "tecnico_especialidades",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_tecnico_categoria_servicio", columnNames = {"tecnico_id", "categoria_codigo", "servicio_codigo"})
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TecnicoEspecialidad {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tecnico_id", nullable = false)
    private Tecnico tecnico;

    @Column(name = "categoria_codigo", nullable = false, length = 80)
    private String categoriaCodigo;

    /** Codigo logico de servicio en MS4 (servicios_catalogo.codigo). Sin FK fisica. */
    @Column(name = "servicio_codigo", length = 80)
    private String servicioCodigo;

    @Column(name = "experiencia_anios")
    private Integer experienciaAnios;

    @Column(name = "modalidad_precio", nullable = false, length = 20)
    private String modalidadPrecio;

    @Column(name = "precio_desde", precision = 12, scale = 2)
    private BigDecimal precioDesde;

    @Column(name = "tarifa_visita", precision = 12, scale = 2)
    private BigDecimal tarifaVisita;

    @Column(nullable = false)
    private Boolean activo;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
