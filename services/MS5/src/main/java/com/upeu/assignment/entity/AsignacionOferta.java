package com.upeu.assignment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "asignacion_ofertas")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AsignacionOferta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "busqueda_id", nullable = false)
    private AsignacionBusqueda busqueda;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "candidato_id", nullable = false)
    private AsignacionCandidato candidato;

    @Column(name = "solicitud_id", nullable = false)
    private Long solicitudId;

    @Column(name = "tecnico_id", nullable = false)
    private Long tecnicoId;

    @Column(nullable = false, length = 30)
    private String estado;

    @Column(name = "enviada_at")
    private Instant enviadaAt;

    @Column(name = "vista_at")
    private Instant vistaAt;

    @Column(name = "expira_at")
    private Instant expiraAt;

    @Column(name = "respondida_at")
    private Instant respondidaAt;

    @Column(name = "respuesta_motivo")
    private String respuestaMotivo;
}
