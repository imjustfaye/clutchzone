package com.clutchzone.repository;

import com.clutchzone.model.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PartidaRepository extends JpaRepository<Partida, Long> {
    List<Partida> findByTorneoOrderByRondaAscIdAsc(Torneo torneo);

    /** SDD-29: cantidad de partidas en un estado (se usa para las partidas JUGADAS). */
    @Query("SELECT COUNT(p) FROM Partida p WHERE p.estado = :estado")
    long contarPorEstado(@Param("estado") EstadoPartida estado);
}
