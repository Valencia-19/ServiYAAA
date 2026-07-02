package com.upeu.technician.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "tecnico_promociones")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class TecnicoPromocion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tecnico_id", nullable = false)
    private Tecnico tecnico;
    @Column(nullable = false, length = 150) private String titulo;
    @Column(nullable = false, length = 500) private String descripcion;
    @Column(name = "precio_promocional", nullable = false, precision = 12, scale = 2) private BigDecimal precioPromocional;
    @Column(length = 500) private String condiciones;
    @Column(name = "valido_desde", nullable = false) private LocalDate validoDesde;
    @Column(name = "valido_hasta", nullable = false) private LocalDate validoHasta;
    @Column(nullable = false, length = 20) private String estado;
    @Column(name = "observacion_admin", length = 500) private String observacionAdmin;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "reviewed_at") private Instant reviewedAt;
}
