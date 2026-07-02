package com.upeu.assignment.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AsignacionOfertaResponse {
    private Long id;
    private Long solicitudId;
    private Long tecnicoId;
    private String estado;
    private Instant enviadaAt;
    private Instant respondidaAt;
}
