package com.clutchzone.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "participaciones_partida")
public class ParticipacionPartida {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_participacion")
    private Long id;

    @Column(name = "puntaje_individual", nullable = false)
    private int puntajeIndividual;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "resultado", nullable = false, length = 10)
    private ResultadoParticipacion resultado;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_partida", nullable = false)
    private Partida partida;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_jugador", nullable = false)
    private Usuario jugador;

    public ParticipacionPartida() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public int getPuntajeIndividual() { return puntajeIndividual; }
    public void setPuntajeIndividual(int puntajeIndividual) { this.puntajeIndividual = puntajeIndividual; }

    public ResultadoParticipacion getResultado() { return resultado; }
    public void setResultado(ResultadoParticipacion resultado) { this.resultado = resultado; }

    public Partida getPartida() { return partida; }
    public void setPartida(Partida partida) { this.partida = partida; }

    public Usuario getJugador() { return jugador; }
    public void setJugador(Usuario jugador) { this.jugador = jugador; }

}
