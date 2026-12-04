package com.clutchzone.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Rol del sistema: ADMINISTRADOR, ORGANIZADOR, JUGADOR, COACH o VISITANTE. */
@Entity
@Table(name = "roles")
public class Rol {

    public static final String ADMINISTRADOR = "ADMINISTRADOR";
    public static final String ORGANIZADOR = "ORGANIZADOR";
    public static final String JUGADOR = "JUGADOR";
    public static final String COACH = "COACH";
    public static final String VISITANTE = "VISITANTE";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_rol")
    private Long id;

    @Column(name = "nombre_rol", nullable = false, unique = true, length = 30)
    private String nombreRol;

    @Column(name = "descripcion", length = 255)
    private String descripcion;

    public Rol() {
    }

    public Rol(String nombreRol, String descripcion) {
        this.nombreRol = nombreRol;
        this.descripcion = descripcion;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNombreRol() { return nombreRol; }
    public void setNombreRol(String nombreRol) { this.nombreRol = nombreRol; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Rol)) return false;
        Rol otro = (Rol) o;
        return nombreRol != null && nombreRol.equals(otro.nombreRol);
    }

    @Override
    public int hashCode() {
        return nombreRol == null ? 0 : nombreRol.hashCode();
    }

    @Override
    public String toString() {
        return nombreRol;
    }
}
