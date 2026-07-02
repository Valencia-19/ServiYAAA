package com.upeu.auth.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class WorkerStatusRequest {
    @NotNull
    private Boolean enabled;
}
