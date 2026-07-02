package com.upeu.payment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
        name = "pagos",
        indexes = {
                @Index(name = "idx_pago_solicitud", columnList = "solicitud_id"),
                @Index(name = "idx_pago_tecnico", columnList = "tecnico_id"),
                @Index(name = "idx_pago_estado", columnList = "estado")
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Pago {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "solicitud_id", nullable = false)
    private Long solicitudId;

    @Column(name = "cliente_id", nullable = false)
    private Long clienteId;

    @Column(name = "cliente_auth_user_id")
    private Long clienteAuthUserId;

    @Column(name = "tecnico_id")
    private Long tecnicoId;

    @Column(name = "tecnico_auth_user_id")
    private Long tecnicoAuthUserId;

    @Column(name = "trabajador_auth_user_id")
    private Long trabajadorAuthUserId;

    @Column(name = "cotizacion_id")
    private Long cotizacionId;

    @Column(name = "idempotency_key", length = 100, unique = true)
    private String idempotencyKey;

    @Column(name = "tipo_pago", nullable = false, length = 30)
    private String tipoPago;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal monto;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal comision;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal neto;

    @Column(name = "costo_pasarela", nullable = false, precision = 10, scale = 2)
    private BigDecimal costoPasarela;

    @Column(nullable = false, length = 3, columnDefinition = "CHAR(3)")
    private String moneda;

    @Column(nullable = false, length = 30)
    private String metodo;

    @Column(name = "referencia_metodo", length = 100)
    private String referenciaMetodo;

    @Column(name = "titular_metodo", length = 150)
    private String titularMetodo;

    @Column(nullable = false, length = 30)
    private String estado;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Column(name = "liberacion_programada_at")
    private Instant liberacionProgramadaAt;

    @Column(name = "liquidado_at")
    private Instant liquidadoAt;

    @Column(name = "cliente_confirmo_at")
    private Instant clienteConfirmoAt;

    @Column(name = "numero_operacion_desembolso", length = 100)
    private String numeroOperacionDesembolso;

    @Column(name = "comprobante_desembolso_codigo", length = 30, unique = true)
    private String comprobanteDesembolsoCodigo;

    @Column(name = "comprobante_desembolso_archivo", length = 500)
    private String comprobanteDesembolsoArchivo;

    @Column(name = "observacion_desembolso", length = 500)
    private String observacionDesembolso;
}
