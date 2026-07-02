package com.upeu.technician.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(
        name = "tecnicos",
        indexes = {
                @Index(name = "uq_tecnico_email", columnList = "email", unique = true),
                @Index(name = "idx_tecnico_activo", columnList = "activo"),
                @Index(name = "idx_tecnico_cliente", columnList = "cliente_id")
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Tecnico {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** ID logico del usuario en MS1 (auth_users.id). Sin FK fisica entre BDs distintas. */
    @Column(name = "auth_user_id", unique = true)
    private Long authUserId;

    /** ID logico del cliente en MS2 (clientes.id). Sin FK fisica entre BDs distintas. */
    @Column(name = "cliente_id")
    private Long clienteId;

    /** Postulacion que origino este perfil (FK fisica, misma BD que MS3). */
    @Column(name = "postulacion_id")
    private Long postulacionId;

    @Column(nullable = false, length = 200)
    private String nombre;

    @Column(nullable = false, length = 255, unique = true)
    private String email;

    @Column(length = 50)
    private String telefono;

    @Column(columnDefinition = "TEXT")
    private String descripcion;

    private Double lat;
    private Double lng;

    @Column(nullable = false)
    private Double ranking;

    @Column(nullable = false)
    private Boolean activo;

    @Column(nullable = false, length = 30)
    private String estado;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;
}
