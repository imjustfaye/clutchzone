package com.clutchzone.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "partidas")
public class Partida {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_partida")
    private Long id;

    @Column(name = "ronda", nullable = false)
    private int ronda;

    @Column(name = "fecha_hora")
    private LocalDateTime fechaHora;

    @Column(name = "puntaje_a")
    private Integer puntajeA;

    @Column(name = "puntaje_b")
    private Integer puntajeB;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "estado", nullable = false, length = 15)
    private EstadoPartida estado = EstadoPartida.PROGRAMADA;

    @Column(name = "motivo_anulacion", length = 255)
    private String motivoAnulacion;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_torneo", nullable = false)
    private Torneo torneo;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_inscripcion_a", nullable = false)
    private Inscripcion inscripcionA;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_inscripcion_b", nullable = false)
    private Inscripcion inscripcionB;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_ganador")
    private Inscripcion ganador;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_organizador_registro")
    private Usuario organizadorRegistro;

    public Partida() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public int getRonda() { return ronda; }
    public void setRonda(int ronda) { this.ronda = ronda; }

    public LocalDateTime getFechaHora() { return fechaHora; }
    public void setFechaHora(LocalDateTime fechaHora) { this.fechaHora = fechaHora; }

    public Integer getPuntajeA() { return puntajeA; }
    public void setPuntajeA(Integer puntajeA) { this.puntajeA = puntajeA; }

    public Integer getPuntajeB() { return puntajeB; }
    public void setPuntajeB(Integer puntajeB) { this.puntajeB = puntajeB; }

    public EstadoPartida getEstado() { return estado; }
    public void setEstado(EstadoPartida estado) { this.estado = estado; }

    public String getMotivoAnulacion() { return motivoAnulacion; }
    public void setMotivoAnulacion(String motivoAnulacion) { this.motivoAnulacion = motivoAnulacion; }

    public Torneo getTorneo() { return torneo; }
    public void setTorneo(Torneo torneo) { this.torneo = torneo; }

    public Inscripcion getInscripcionA() { return inscripcionA; }
    public void setInscripcionA(Inscripcion inscripcionA) { this.inscripcionA = inscripcionA; }

    public Inscripcion getInscripcionB() { return inscripcionB; }
    public void setInscripcionB(Inscripcion inscripcionB) { this.inscripcionB = inscripcionB; }

    public Inscripcion getGanador() { return ganador; }
    public void setGanador(Inscripcion ganador) { this.ganador = ganador; }

    public Usuario getOrganizadorRegistro() { return organizadorRegistro; }
    public void setOrganizadorRegistro(Usuario organizadorRegistro) { this.organizadorRegistro = organizadorRegistro; }

}
