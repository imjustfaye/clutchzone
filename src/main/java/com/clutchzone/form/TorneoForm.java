package com.clutchzone.form;

import com.clutchzone.model.Modalidad;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;

/** Formulario de creación y edición de torneos (SDD-11). */
public class TorneoForm {

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 100, message = "Máximo 100 caracteres")
    private String nombre;

    @NotNull(message = "Selecciona un videojuego")
    private Long videojuegoId;

    @NotNull(message = "Selecciona la modalidad")
    private Modalidad modalidad;

    @NotNull(message = "Los cupos son obligatorios")
    @Min(value = 2, message = "Debe haber al menos 2 cupos")
    private Integer cuposMaximos;

    @NotNull(message = "La fecha de inicio es obligatoria")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime fechaInicio;

    @NotNull(message = "La fecha de fin es obligatoria")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime fechaFin;

    @Size(max = 150, message = "Máximo 150 caracteres")
    private String premio;

    public String getPremio() { return premio; }
    /** El premio es opcional: un texto vacío se guarda como ausencia de premio. */
    public void setPremio(String v) { this.premio = (v == null || v.isBlank()) ? null : v.trim(); }

    public String getNombre() { return nombre; }
    public void setNombre(String v) { this.nombre = v == null ? null : v.trim(); }

    public Long getVideojuegoId() { return videojuegoId; }
    public void setVideojuegoId(Long videojuegoId) { this.videojuegoId = videojuegoId; }

    public Modalidad getModalidad() { return modalidad; }
    public void setModalidad(Modalidad modalidad) { this.modalidad = modalidad; }

    public Integer getCuposMaximos() { return cuposMaximos; }
    public void setCuposMaximos(Integer cuposMaximos) { this.cuposMaximos = cuposMaximos; }

    public LocalDateTime getFechaInicio() { return fechaInicio; }
    public void setFechaInicio(LocalDateTime fechaInicio) { this.fechaInicio = fechaInicio; }

    public LocalDateTime getFechaFin() { return fechaFin; }
    public void setFechaFin(LocalDateTime fechaFin) { this.fechaFin = fechaFin; }
}
