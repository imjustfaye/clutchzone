package com.clutchzone.repository;

import com.clutchzone.dto.EstadisticaJuego;
import com.clutchzone.dto.EstadisticaJugador;
import com.clutchzone.model.EstadoPartida;
import com.clutchzone.model.ParticipacionPartida;
import com.clutchzone.model.Partida;
import com.clutchzone.model.ResultadoParticipacion;
import com.clutchzone.model.Torneo;
import com.clutchzone.model.Usuario;
import com.clutchzone.model.Videojuego;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ParticipacionPartidaRepository extends JpaRepository<ParticipacionPartida, Long> {

    List<ParticipacionPartida> findByPartida(Partida partida);

    /**
     * SDD-25: partidas jugadas, victorias y puntos de un jugador, por videojuego.
     * Solo cuentan las partidas en el estado indicado (JUGADA): las ANULADAS quedan excluidas.
     * Todos los valores entran como parámetros nombrados.
     */
    @Query("SELECT new com.clutchzone.dto.EstadisticaJuego("
         + "v.nombre, COUNT(pp), "
         + "SUM(CASE WHEN pp.resultado = :victoria THEN 1 ELSE 0 END), "
         + "SUM(pp.puntajeIndividual)) "
         + "FROM ParticipacionPartida pp "
         + "JOIN pp.partida p JOIN p.torneo t JOIN t.videojuego v "
         + "WHERE pp.jugador = :jugador AND p.estado = :estado "
         + "GROUP BY v.id, v.nombre "
         + "ORDER BY v.nombre")
    List<EstadisticaJuego> estadisticasPorJugador(@Param("jugador") Usuario jugador,
                                                  @Param("estado") EstadoPartida estado,
                                                  @Param("victoria") ResultadoParticipacion victoria);

    /**
     * SDD-26: estadísticas de un grupo de jugadores (los miembros de un equipo) en UN videojuego,
     * contando solo las partidas en el estado indicado (JUGADA). Los jugadores sin partidas no
     * aparecen en el resultado: el controlador los completa con ceros.
     */
    @Query("SELECT new com.clutchzone.dto.EstadisticaJugador("
         + "j.id, j.nombreUsuario, COUNT(pp), "
         + "SUM(CASE WHEN pp.resultado = :victoria THEN 1 ELSE 0 END), "
         + "SUM(pp.puntajeIndividual)) "
         + "FROM ParticipacionPartida pp "
         + "JOIN pp.jugador j JOIN pp.partida p JOIN p.torneo t "
         + "WHERE j IN :jugadores AND t.videojuego = :videojuego AND p.estado = :estado "
         + "GROUP BY j.id, j.nombreUsuario")
    List<EstadisticaJugador> estadisticasDeJugadores(@Param("jugadores") Collection<Usuario> jugadores,
                                                     @Param("videojuego") Videojuego videojuego,
                                                     @Param("estado") EstadoPartida estado,
                                                     @Param("victoria") ResultadoParticipacion victoria);

    /**
     * SDD-27: ranking de un videojuego. Ordena por victorias y, en caso de empate, por puntos
     * acumulados (luego por nombre, para que el orden sea estable). Solo cuentan partidas JUGADA.
     * El tamaño del ranking (10) lo fija el Pageable que envía el controlador.
     */
    @Query("SELECT new com.clutchzone.dto.EstadisticaJugador("
         + "j.id, j.nombreUsuario, COUNT(pp), "
         + "SUM(CASE WHEN pp.resultado = :victoria THEN 1 ELSE 0 END), "
         + "SUM(pp.puntajeIndividual)) "
         + "FROM ParticipacionPartida pp "
         + "JOIN pp.jugador j JOIN pp.partida p JOIN p.torneo t "
         + "WHERE t.videojuego = :videojuego AND p.estado = :estado "
         + "GROUP BY j.id, j.nombreUsuario "
         + "ORDER BY SUM(CASE WHEN pp.resultado = :victoria THEN 1 ELSE 0 END) DESC, "
         + "SUM(pp.puntajeIndividual) DESC, j.nombreUsuario ASC")
    List<EstadisticaJugador> rankingPorVideojuego(@Param("videojuego") Videojuego videojuego,
                                                  @Param("estado") EstadoPartida estado,
                                                  @Param("victoria") ResultadoParticipacion victoria,
                                                  Pageable pageable);

    /**
     * SDD-29: jugadores con más partidas jugadas en toda la plataforma. El tamaño de la lista
     * (5) lo fija el Pageable del controlador. Solo cuentan partidas en el estado indicado.
     */
    @Query("SELECT new com.clutchzone.dto.EstadisticaJugador("
         + "j.id, j.nombreUsuario, COUNT(pp), "
         + "SUM(CASE WHEN pp.resultado = :victoria THEN 1 ELSE 0 END), "
         + "SUM(pp.puntajeIndividual)) "
         + "FROM ParticipacionPartida pp "
         + "JOIN pp.jugador j JOIN pp.partida p "
         + "WHERE p.estado = :estado "
         + "GROUP BY j.id, j.nombreUsuario "
         + "ORDER BY COUNT(pp) DESC, j.nombreUsuario ASC")
    List<EstadisticaJugador> jugadoresConMasPartidas(@Param("estado") EstadoPartida estado,
                                                     @Param("victoria") ResultadoParticipacion victoria,
                                                     Pageable pageable);

    /**
     * Panel: torneos en los que el jugador llegó a jugar al menos una partida (individual o con
     * un equipo, aunque después haya salido de él). Alimenta el historial.
     */
    @Query("SELECT DISTINCT p.torneo FROM ParticipacionPartida pp JOIN pp.partida p WHERE pp.jugador = :jugador")
    List<Torneo> torneosJugados(@Param("jugador") Usuario jugador);
}
