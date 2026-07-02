package com.upeu.payment.mapper;

import com.upeu.payment.dto.response.CotizacionResponse;
import com.upeu.payment.entity.Cotizacion;
import org.springframework.stereotype.Component;

@Component
public class CotizacionMapper {
    public CotizacionResponse toResponse(Cotizacion c) {
        return CotizacionResponse.builder()
                .id(c.getId())
                .solicitudId(c.getSolicitudId())
                .clienteId(c.getClienteId())
                .clienteAuthUserId(c.getClienteAuthUserId())
                .tecnicoId(c.getTecnicoId())
                .trabajadorAuthUserId(c.getTrabajadorAuthUserId())
                .modalidadPrecio(c.getModalidadPrecio())
                .descripcion(c.getDescripcion())
                .cantidad(c.getCantidad())
                .unidad(c.getUnidad())
                .precioUnitario(c.getPrecioUnitario())
                .manoObra(c.getManoObra())
                .materiales(c.getMateriales())
                .tarifaVisita(c.getTarifaVisita())
                .descuento(c.getDescuento())
                .subtotal(c.getSubtotal())
                .total(c.getTotal())
                .moneda(c.getMoneda())
                .requiereVisita(c.getRequiereVisita())
                .version(c.getVersion())
                .estado(c.getEstado())
                .vigenteHasta(c.getVigenteHasta())
                .aceptadaAt(c.getAceptadaAt())
                .createdAt(c.getCreatedAt())
                .updatedAt(c.getUpdatedAt())
                .build();
    }
}
