package com.clutchzone.form;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

/**
 * Formulario del CRUD de usuarios del Administrador (SDD-08).
 * La clave se valida en el controlador: es obligatoria al crear y opcional al editar.
 * Aquí el nombre de usuario no se restringe a un patrón (a diferencia del registro público);
 * la seguridad de lo que se muestra la da th:text, que escapa el HTML (SDD-30).
 */
public class UsuarioAdminForm {

    private Long id;

    @NotBlank(message = "El nombre completo es obligatorio")
    @Size(max = 120, message = "Máximo 120 caracteres")
    private String nombreCompleto;

    @NotBlank(message = "El nombre de usuario es obligatorio")
    @Size(max = 50, message = "Máximo 50 caracteres")
    private String nombreUsuario;

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "Escribe un correo válido")
    @Size(max = 120, message = "Máximo 120 caracteres")
    private String correo;

    private String clave;

    /** Nombres de los roles marcados (ADMINISTRADOR, ORGANIZADOR, JUGADOR, COACH, VISITANTE). */
    private List<String> roles = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNombreCompleto() { return nombreCompleto; }
    public void setNombreCompleto(String v) { this.nombreCompleto = v == null ? null : v.trim(); }

    public String getNombreUsuario() { return nombreUsuario; }
    public void setNombreUsuario(String v) { this.nombreUsuario = v == null ? null : v.trim(); }

    public String getCorreo() { return correo; }
    public void setCorreo(String v) { this.correo = v == null ? null : v.trim().toLowerCase(); }

    public String getClave() { return clave; }
    public void setClave(String clave) { this.clave = clave; }

    public List<String> getRoles() { return roles; }
    public void setRoles(List<String> roles) { this.roles = roles == null ? new ArrayList<>() : roles; }
}
