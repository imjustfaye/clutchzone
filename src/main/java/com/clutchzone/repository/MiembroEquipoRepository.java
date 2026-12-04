package com.clutchzone.repository;

import com.clutchzone.model.Equipo;
import com.clutchzone.model.MiembroEquipo;
import com.clutchzone.model.Usuario;
import com.clutchzone.model.Videojuego;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MiembroEquipoRepository extends JpaRepository<MiembroEquipo, Long> {

    List<MiembroEquipo> findByEquipoAndActivoTrueOrderByJugadorNombreUsuarioAsc(Equipo equipo);

    long countByEquipoAndActivoTrue(Equipo equipo);

    Optional<MiembroEquipo> findByEquipoAndJugador(Equipo equipo, Usuario jugador);

    /** SDD-12: ¿el jugador ya integra, de forma activa, otro equipo del mismo videojuego? */
    @Query("SELECT COUNT(m) FROM MiembroEquipo m "
         + "WHERE m.jugador = :jugador AND m.activo = true AND m.equipo.activo = true "
         + "AND m.equipo.videojuego = :videojuego AND m.equipo.id <> :equipoId")
    long contarEnOtroEquipoDelJuego(@Param("jugador") Usuario jugador,
                                    @Param("videojuego") Videojuego videojuego,
                                    @Param("equipoId") Long equipoId);

    /** Panel: equipos a los que pertenece un jugador (membresía activa). */
    List<MiembroEquipo> findByJugadorAndActivoTrueOrderByEquipoNombreAsc(Usuario jugador);
}
