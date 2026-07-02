package com.upeu.user.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ClienteRequest {
    private Long authUserId;

    @Size(max = 200)
    private String nombre;

    @Size(max = 120)
    private String nombres;

    @Size(max = 120)
    private String apellidos;

    @Size(max = 20)
    private String dni;

    @Size(max = 255)
    @Email
    private String email;

    @Size(max = 255)
    @Email
    private String emailContacto;

    @Size(max = 50)
    private String telefono;

    @Size(max = 255)
    private String direccion;

    @Size(max = 500)
    private String fotoPerfilUrl;

    @Size(max = 30)
    private String estadoPerfil;

    @NotNull
    private List<ClienteDireccionRequest> direcciones = new ArrayList<>();

    private ClientePreferenciaRequest preferencia;
}
