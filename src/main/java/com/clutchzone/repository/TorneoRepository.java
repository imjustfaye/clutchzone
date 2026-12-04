package com.clutchzone.repository;

import com.clutchzone.model.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TorneoRepository extends JpaRepository<Torneo, Long> {
    List<Torneo> findByOrganizadorOrderByFechaInicioDesc(Usuario organizador);

    List<Torneo> findByEstadoOrderByFechaInicioAsc(EstadoTorneo estado);

    /** Lobby: todos los torneos que ya son públicos (cualquier estado menos BORRADOR). */
    List<Torneo> findByEstadoNotOrderByFechaInicioDesc(EstadoTorneo estado);

    /** SDD-29: cantidad de torneos por estado. */
    @Query("SELECT t.estado, COUNT(t) FROM Torneo t GROUP BY t.estado")
    List<Object[]> contarPorEstado();
}
