package com.upeu.servicerequest.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SolicitudResponse {
    private Long id;
    private String codigo;
    private Long clienteId;
    private Long clienteAuthUserId;
    private Long categoriaId;
    private String categoriaCodigo;
    private String categoriaNombre;
    private Long servicioId;
    private String servicioCodigo;
    private String servicioNombre;
    private String descripcion;
    private String direccionTexto;
    private String referencia;
    private Double lat;
    private Double lng;
    private String estado;
    private String prioridad;
    private Long tecnicoAsignadoId;
    private Long asignacionId;
    private java.math.BigDecimal precioEstimado;
    private Boolean requiereCotizacion;
    private java.math.BigDecimal presupuestoCliente;
    private Instant fechaProgramada;
    private Instant fechaFinalizacion;
    private String motivoCancelacion;
    private Instant createdAt;
    private Instant updatedAt;
    @Builder.Default
    private List<SolicitudArchivoResponse> archivos = new ArrayList<>();
    @Builder.Default
    private List<SolicitudEstadoHistorialResponse> historial = new ArrayList<>();
    private SolicitudCancelacionResponse cancelacion;
}
