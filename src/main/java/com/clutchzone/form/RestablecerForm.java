package com.clutchzone.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Formulario para fijar la nueva contraseña con el token del correo (SDD-05). */
public class RestablecerForm {

    private String token;

    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
    private String clave;

    @NotBlank(message = "Confirma la contraseña")
    private String confirmarClave;

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public String getClave() { return clave; }
    public void setClave(String clave) { this.clave = clave; }

    public String getConfirmarClave() { return confirmarClave; }
    public void setConfirmarClave(String confirmarClave) { this.confirmarClave = confirmarClave; }
}
