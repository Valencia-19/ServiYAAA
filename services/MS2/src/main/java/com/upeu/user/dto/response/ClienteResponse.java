package com.upeu.user.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClienteResponse {
    private Long id;
    private Long authUserId;
    private String nombre;
    private String nombres;
    private String apellidos;
    private String dni;
    private String email;
    private String emailContacto;
    private String telefono;
    private String direccion;
    private String fotoPerfilUrl;
    private String estadoPerfil;
    private Instant createdAt;
    private Instant updatedAt;
    @Builder.Default
    private List<ClienteDireccionResponse> direcciones = new ArrayList<>();
    private ClientePreferenciaResponse preferencia;
}
