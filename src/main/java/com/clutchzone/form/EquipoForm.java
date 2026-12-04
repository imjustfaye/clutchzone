package com.clutchzone.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Formulario de creación de equipos del Coach (SDD-12). */
public class EquipoForm {

    @NotBlank(message = "El nombre del equipo es obligatorio")
    @Size(max = 80, message = "Máximo 80 caracteres")
    private String nombre;

    @NotNull(message = "Selecciona un videojuego")
    private Long videojuegoId;

    public String getNombre() { return nombre; }
    public void setNombre(String v) { this.nombre = v == null ? null : v.trim(); }

    public Long getVideojuegoId() { return videojuegoId; }
    public void setVideojuegoId(Long videojuegoId) { this.videojuegoId = videojuegoId; }
}
