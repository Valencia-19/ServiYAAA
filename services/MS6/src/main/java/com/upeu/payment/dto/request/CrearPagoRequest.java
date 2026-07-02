package com.upeu.payment.dto.request;

import com.upeu.payment.entity.TipoPago;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CrearPagoRequest {
    @NotNull
    private Long solicitudId;

    @NotNull
    private Long clienteId;

    private Long tecnicoId;

    private Long cotizacionId;

    @NotNull
    @DecimalMin("0.01")
    private BigDecimal monto;

    @NotBlank
    @Size(max = 30)
    private String metodo;

    @NotBlank
    @Size(max = 100)
    private String idempotencyKey;

    private TipoPago tipoPago;

    @Size(max = 100)
    private String referenciaMetodo;

    @Size(max = 150)
    private String titularMetodo;

    @NotBlank
    @Size(max = 20)
    private String tipoComprobante;

    @NotBlank
    @Size(max = 10)
    private String tipoDocumento;

    @NotBlank
    @Size(max = 20)
    private String numeroDocumento;

    @NotBlank
    @Size(max = 200)
    private String nombreReceptor;

    @Size(max = 255)
    private String direccionReceptor;

    @Email
    @Size(max = 255)
    private String emailReceptor;
}
