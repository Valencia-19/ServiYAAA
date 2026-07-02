package com.upeu.payment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
        name = "cotizaciones_pago",
        indexes = {
                @Index(name = "idx_cotizacion_solicitud", columnList = "solicitud_id"),
                @Index(name = "idx_cotizacion_cliente_auth", columnList = "cliente_auth_user_id"),
                @Index(name = "idx_cotizacion_estado", columnList = "estado")
        },
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_cotizacion_solicitud_version", columnNames = {"solicitud_id", "version"})
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Cotizacion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "solicitud_id", nullable = false)
    private Long solicitudId;

    @Column(name = "cliente_id", nullable = false)
    private Long clienteId;

    @Column(name = "cliente_auth_user_id", nullable = false)
    private Long clienteAuthUserId;

    @Column(name = "tecnico_id")
    private Long tecnicoId;

    @Column(name = "trabajador_auth_user_id", nullable = false)
    private Long trabajadorAuthUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "modalidad_precio", nullable = false, length = 30)
    private ModalidadPrecio modalidadPrecio;

    @Column(nullable = false, length = 1000)
    private String descripcion;

    @Column(precision = 12, scale = 3)
    private BigDecimal cantidad;

    @Column(length = 30)
    private String unidad;

    @Column(name = "precio_unitario", precision = 12, scale = 2)
    private BigDecimal precioUnitario;

    @Column(name = "mano_obra", nullable = false, precision = 12, scale = 2)
    private BigDecimal manoObra;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal materiales;

    @Column(name = "tarifa_visita", nullable = false, precision = 12, scale = 2)
    private BigDecimal tarifaVisita;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal descuento;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotal;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    @Column(nullable = false, length = 3, columnDefinition = "CHAR(3)")
    private String moneda;

    @Column(name = "requiere_visita", nullable = false)
    private Boolean requiereVisita;

    @Column(nullable = false)
    private Integer version;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EstadoCotizacion estado;

    @Column(name = "vigente_hasta", nullable = false)
    private Instant vigenteHasta;

    @Column(name = "aceptada_at")
    private Instant aceptadaAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;
}
