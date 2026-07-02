package com.upeu.user.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class TecnicoFavoritoResponse {
    private Long id;
    private Long tecnicoId;
    private Instant createdAt;
}
