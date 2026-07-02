package com.upeu.payment.dto.request;

import jakarta.validation.constraints.Size;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class RegistrarDesembolsoRequest {
    @Size(max = 100) private String numeroOperacion;
    @Size(max = 500) private String observacion;
}
