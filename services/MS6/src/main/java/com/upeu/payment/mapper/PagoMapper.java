package com.upeu.payment.mapper;

import com.upeu.payment.dto.response.PagoResponse;
import com.upeu.payment.entity.Pago;
import org.springframework.stereotype.Component;

@Component
public class PagoMapper {
    public PagoResponse toResponse(Pago p) {
        return PagoResponse.builder()
                .id(p.getId())
                .solicitudId(p.getSolicitudId())
                .clienteId(p.getClienteId())
                .clienteAuthUserId(p.getClienteAuthUserId())
                .tecnicoId(p.getTecnicoId())
                .tecnicoAuthUserId(p.getTecnicoAuthUserId())
                .trabajadorAuthUserId(p.getTrabajadorAuthUserId())
                .cotizacionId(p.getCotizacionId())
                .idempotencyKey(p.getIdempotencyKey())
                .tipoPago(p.getTipoPago())
                .monto(p.getMonto())
                .comision(p.getComision())
                .neto(p.getNeto())
                .costoPasarela(p.getCostoPasarela())
                .moneda(p.getMoneda())
                .metodo(p.getMetodo())
                .referenciaMetodo(p.getReferenciaMetodo())
                .titularMetodo(p.getTitularMetodo())
                .estado(p.getEstado())
                .createdAt(p.getCreatedAt())
                .updatedAt(p.getUpdatedAt())
                .liberacionProgramadaAt(p.getLiberacionProgramadaAt())
                .liquidadoAt(p.getLiquidadoAt())
                .clienteConfirmoAt(p.getClienteConfirmoAt())
                .numeroOperacionDesembolso(p.getNumeroOperacionDesembolso())
                .comprobanteDesembolsoCodigo(p.getComprobanteDesembolsoCodigo())
                .comprobanteDesembolsoUrl(p.getComprobanteDesembolsoCodigo() == null ? null
                        : "/api/v1/pagos/" + p.getId() + "/comprobante-desembolso")
                .observacionDesembolso(p.getObservacionDesembolso())
                .build();
    }
}

