package com.upeu.payment.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "cuentas_desembolso", uniqueConstraints = {
        @UniqueConstraint(name = "uq_cuenta_desembolso_tecnico", columnNames = "tecnico_id"),
        @UniqueConstraint(name = "uq_cuenta_desembolso_auth", columnNames = "tecnico_auth_user_id")
})
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class CuentaDesembolso {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "tecnico_id", nullable = false) private Long tecnicoId;
    @Column(name = "tecnico_auth_user_id", nullable = false) private Long tecnicoAuthUserId;
    @Column(nullable = false, length = 30) private String metodo;
    @Column(nullable = false, length = 150) private String titular;
    @Column(name = "tipo_documento", nullable = false, length = 10) private String tipoDocumento;
    @Column(name = "numero_documento", nullable = false, length = 20) private String numeroDocumento;
    @Column(name = "telefono_yape", length = 15) private String telefonoYape;
    @Column(length = 100) private String banco;
    @Column(name = "numero_cuenta", length = 30) private String numeroCuenta;
    @Column(length = 30) private String cci;
    @Column(nullable = false, length = 20) private String estado;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at") private Instant updatedAt;
}
