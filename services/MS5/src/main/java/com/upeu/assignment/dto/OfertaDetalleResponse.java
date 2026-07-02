package com.upeu.assignment.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Getter
@Builder
public class OfertaDetalleResponse {
    private Long ofertaId;
    private Long solicitudId;
    private Long tecnicoId;
    private String estadoOferta;
    private String categoriaNombre;
    private String servicioNombre;
    private String descripcionProblema;
    private String prioridad;
    private BigDecimal presupuestoCliente;
    private Instant fechaProgramada;
    private Double distanciaKm;
    private String direccionTexto;
    private String referencia;
    private Double lat;
    private Double lng;
    private boolean ubicacionExactaDisponible;
    private List<SolicitudArchivoDto> archivos;
    private Instant enviadaAt;
    private Instant vistaAt;
    private Instant expiraAt;
    private Long cotizacionId;
    private Integer cotizacionVersion;
    private String modalidadPrecio;
    private String alcanceCotizacion;
    private BigDecimal totalCotizacion;
    private String monedaCotizacion;
}
