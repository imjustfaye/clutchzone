package com.clutchzone.repository;

import com.clutchzone.model.Videojuego;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VideojuegoRepository extends JpaRepository<Videojuego, Long> {

    List<Videojuego> findByActivoTrueOrderByNombreAsc();

    Optional<Videojuego> findByNombre(String nombre);

    boolean existsByNombre(String nombre);

    // SDD-09: ¿el juego ya tiene torneos o equipos asociados? (JPQL con parámetro nombrado)
    @Query("SELECT COUNT(t) FROM Torneo t WHERE t.videojuego.id = :id")
    long contarTorneos(@Param("id") Long id);

    @Query("SELECT COUNT(e) FROM Equipo e WHERE e.videojuego.id = :id")
    long contarEquipos(@Param("id") Long id);
}
