package com.clutchzone.form;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Objeto del formulario de registro público (SDD-01). Se enlaza con th:object. */
public class RegistroForm {

    @NotBlank(message = "El nombre completo es obligatorio")
    @Size(max = 120, message = "Máximo 120 caracteres")
    private String nombreCompleto;

    @NotBlank(message = "El nombre de usuario es obligatorio")
    @Pattern(regexp = "^[A-Za-z0-9_.-]{3,30}$",
            message = "Entre 3 y 30 caracteres: letras, números, punto, guion y guion bajo")
    private String nombreUsuario;

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "Escribe un correo válido")
    @Size(max = 120, message = "Máximo 120 caracteres")
    private String correo;

    // Máximo 72: es el límite de BCrypt.
    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
    private String clave;

    public String getNombreCompleto() { return nombreCompleto; }
    public void setNombreCompleto(String v) { this.nombreCompleto = v == null ? null : v.trim(); }

    public String getNombreUsuario() { return nombreUsuario; }
    public void setNombreUsuario(String v) { this.nombreUsuario = v == null ? null : v.trim(); }

    public String getCorreo() { return correo; }
    public void setCorreo(String v) { this.correo = v == null ? null : v.trim().toLowerCase(); }

    public String getClave() { return clave; }
    public void setClave(String clave) { this.clave = clave; }
}
