package com.upeu.technician.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "postulaciones_tecnico",
        indexes = {
                @Index(name = "idx_postulacion_auth_user", columnList = "auth_user_id"),
                @Index(name = "idx_postulacion_estado", columnList = "estado")
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PostulacionTecnico {

    public static final String PENDIENTE = "PENDIENTE";
    public static final String APROBADA = "APROBADA";
    public static final String RECHAZADA = "RECHAZADA";
    public static final String OBSERVADA = "OBSERVADA";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** ID logico de MS1 (auth_users.id). Sin FK fisica entre BDs distintas. */
    @Column(name = "auth_user_id", nullable = false)
    private Long authUserId;

    /** ID logico de MS2 (clientes.id), opcional. Sin FK fisica entre BDs distintas. */
    @Column(name = "cliente_id")
    private Long clienteId;

    @Column(name = "nombre_publico", nullable = false, length = 150)
    private String nombrePublico;

    @Column(name = "telefono_trabajo", length = 50)
    private String telefonoTrabajo;

    @Column(name = "nombre_comercial", length = 150)
    private String nombreComercial;

    @Column(name = "experiencia_anios")
    private Integer experienciaAnios;

    @Column(name = "descripcion_experiencia", columnDefinition = "TEXT")
    private String descripcionExperiencia;

    @Column(nullable = false, length = 30)
    private String estado;

    @Column(name = "observacion_admin", columnDefinition = "TEXT")
    private String observacionAdmin;

    /** ID logico de MS1 (auth_users.id) del admin que reviso. */
    @Column(name = "revisado_por_auth_user_id")
    private Long revisadoPorAuthUserId;

    @Column(name = "fecha_postulacion", nullable = false, updatable = false)
    private Instant fechaPostulacion;

    @Column(name = "fecha_revision")
    private Instant fechaRevision;

    @Builder.Default
    @OneToMany(mappedBy = "postulacion", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<PostulacionDocumento> documentos = new ArrayList<>();
}
