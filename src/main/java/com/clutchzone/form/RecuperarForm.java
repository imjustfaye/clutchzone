package com.clutchzone.form;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Formulario para pedir el enlace de recuperación (SDD-04). */
public class RecuperarForm {

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "Escribe un correo válido")
    private String correo;

    public String getCorreo() { return correo; }
    public void setCorreo(String v) { this.correo = v == null ? null : v.trim().toLowerCase(); }
}
