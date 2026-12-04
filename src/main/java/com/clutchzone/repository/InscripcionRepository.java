package com.clutchzone.repository;

import com.clutchzone.model.Equipo;
import com.clutchzone.model.EstadoInscripcion;
import com.clutchzone.model.Inscripcion;
import com.clutchzone.model.Torneo;
import com.clutchzone.model.Usuario;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InscripcionRepository extends JpaRepository<Inscripcion, Long> {

    List<Inscripcion> findByTorneo(Torneo torneo);

    /** Inscripciones individuales de un jugador (SDD-13). */
    List<Inscripcion> findByJugador(Usuario jugador);

    boolean existsByTorneoAndJugador(Torneo torneo, Usuario jugador);

    /** Inscripciones de equipos (SDD-14). */
    List<Inscripcion> findByEquipoIn(Collection<Equipo> equipos);

    boolean existsByTorneoAndEquipo(Torneo torneo, Equipo equipo);

    /** SDD-15: inscripciones de un torneo, de la más antigua a la más reciente. */
    List<Inscripcion> findByTorneoOrderByFechaRegistroAscIdAsc(Torneo torneo);

    long countByTorneoAndEstado(Torneo torneo, EstadoInscripcion estado);

    /** SDD-16: inscripciones aprobadas (o de otro estado) de un torneo. */
    List<Inscripcion> findByTorneoAndEstado(Torneo torneo, EstadoInscripcion estado);

    /** Panel: inscripciones de los equipos en los que el jugador es miembro activo. */
    @Query("SELECT i FROM Inscripcion i WHERE i.equipo IN "
         + "(SELECT m.equipo FROM MiembroEquipo m WHERE m.jugador = :jugador AND m.activo = true)")
    List<Inscripcion> inscripcionesDeEquiposDelJugador(@Param("jugador") Usuario jugador);
}
