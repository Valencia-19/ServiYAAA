package com.upeu.servicerequest.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "solicitudes_servicio",
        indexes = {
                @Index(name = "idx_solicitud_estado", columnList = "estado"),
                @Index(name = "idx_solicitud_tecnico", columnList = "tecnico_asignado_id"),
                @Index(name = "idx_solicitud_cliente", columnList = "cliente_id"),
                @Index(name = "idx_solicitud_categoria", columnList = "categoria_id"),
                @Index(name = "idx_solicitud_servicio", columnList = "servicio_id")
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SolicitudServicio {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 30, unique = true)
    private String codigo;

    @Column(name = "cliente_id", nullable = false)
    private Long clienteId;

    @Column(name = "cliente_auth_user_id")
    private Long clienteAuthUserId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "categoria_id")
    private CategoriaServicio categoria;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "servicio_id")
    private ServicioCatalogo servicio;

    @Column(nullable = false, length = 500)
    private String descripcion;

    @Column(name = "direccion_texto", length = 255)
    private String direccionTexto;

    @Column(length = 255)
    private String referencia;

    @Column(nullable = false)
    private Double lat;

    @Column(nullable = false)
    private Double lng;

    @Column(nullable = false, length = 30)
    private String estado;

    @Column(length = 20)
    private String prioridad;

    @Column(name = "tecnico_asignado_id")
    private Long tecnicoAsignadoId;

    @Column(name = "asignacion_id")
    private Long asignacionId;

    @Column(name = "precio_estimado")
    private java.math.BigDecimal precioEstimado;

    @Column(name = "requiere_cotizacion", nullable = false)
    private Boolean requiereCotizacion;

    @Column(name = "presupuesto_cliente", precision = 12, scale = 2)
    private java.math.BigDecimal presupuestoCliente;

    @Column(name = "fecha_programada")
    private Instant fechaProgramada;

    @Column(name = "fecha_finalizacion")
    private Instant fechaFinalizacion;

    @Column(name = "motivo_cancelacion", length = 255)
    private String motivoCancelacion;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Builder.Default
    @OneToMany(mappedBy = "solicitud", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SolicitudArchivo> archivos = new ArrayList<>();

    @Builder.Default
    @OneToMany(mappedBy = "solicitud", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SolicitudEstadoHistorial> historial = new ArrayList<>();

    @OneToOne(mappedBy = "solicitud", cascade = CascadeType.ALL, orphanRemoval = true)
    private SolicitudCancelacion cancelacion;
}
