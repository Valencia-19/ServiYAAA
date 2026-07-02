package com.upeu.technician.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class RevisarPromocionRequest {
    @Size(max = 500) private String observacion;
}
