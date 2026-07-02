package com.upeu.assignment.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SolicitudResponse {
    private Long id;
    private Long clienteId;
    private Long clienteAuthUserId;
    private Long categoriaId;
    private String categoriaCodigo;
    private String categoriaNombre;
    private Long servicioId;
    private String servicioCodigo;
    private String servicioNombre;
    private String estado;
    private Long tecnicoAsignadoId;
    private Double lat;
    private Double lng;
    private java.time.Instant fechaProgramada;
    private Boolean requiereCotizacion;
    private java.math.BigDecimal presupuestoCliente;
    private String descripcion;
    private String direccionTexto;
    private String referencia;
    private String prioridad;
    private java.util.List<SolicitudArchivoDto> archivos;
}
