package com.clutchzone.repository;

import com.clutchzone.model.Equipo;
import com.clutchzone.model.Usuario;
import com.clutchzone.model.Videojuego;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EquipoRepository extends JpaRepository<Equipo, Long> {

    List<Equipo> findByCoachOrderByNombreAsc(Usuario coach);

    boolean existsByNombreAndVideojuego(String nombre, Videojuego videojuego);
}
