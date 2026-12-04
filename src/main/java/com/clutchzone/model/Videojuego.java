package com.clutchzone.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Videojuego del catálogo. Define cuántos jugadores integran un equipo. */
@Entity
@Table(name = "videojuegos")
public class Videojuego {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_videojuego")
    private Long id;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 80)
    @Column(name = "nombre", nullable = false, unique = true, length = 80)
    private String nombre;

    @NotBlank(message = "El género es obligatorio")
    @Size(max = 50)
    @Column(name = "genero", nullable = false, length = 50)
    private String genero;

    @NotBlank(message = "La plataforma es obligatoria")
    @Size(max = 50)
    @Column(name = "plataforma", nullable = false, length = 50)
    private String plataforma;

    @Min(value = 1, message = "Debe haber al menos 1 jugador por equipo")
    @Column(name = "jugadores_por_equipo", nullable = false)
    private int jugadoresPorEquipo = 1;

    @Column(name = "activo", nullable = false)
    private boolean activo = true;

    public Videojuego() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getGenero() { return genero; }
    public void setGenero(String genero) { this.genero = genero; }

    public String getPlataforma() { return plataforma; }
    public void setPlataforma(String plataforma) { this.plataforma = plataforma; }

    public int getJugadoresPorEquipo() { return jugadoresPorEquipo; }
    public void setJugadoresPorEquipo(int jugadoresPorEquipo) { this.jugadoresPorEquipo = jugadoresPorEquipo; }

    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
