package com.clutchzone.controller;

import com.clutchzone.form.UsuarioAdminForm;
import com.clutchzone.model.Rol;
import com.clutchzone.model.Usuario;
import com.clutchzone.repository.RolRepository;
import com.clutchzone.repository.UsuarioRepository;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * CRUD de usuarios y asignación de roles (SDD-08). Solo ADMINISTRADOR (ver SecurityConfig).
 * Sin capa Service: el controlador invoca directamente a los repositorios JPA.
 * Los usuarios no se eliminan: se inactivan, y un usuario inactivo no puede iniciar sesión.
 */
@Controller
@RequestMapping("/admin/usuarios")
public class AdminUsuarioController {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminUsuarioController(UsuarioRepository usuarioRepository,
                                  RolRepository rolRepository,
                                  PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // ------------------------------------------------------------ consultar

    @GetMapping
    public String listar(Model model, Principal principal) {
        model.addAttribute("usuarios", usuarioRepository.findAll(Sort.by("id")));
        model.addAttribute("actual", principal.getName());
        return "admin/usuarios";
    }

    // ------------------------------------------------------------ crear

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        UsuarioAdminForm form = new UsuarioAdminForm();
        form.getRoles().add(Rol.JUGADOR);
        model.addAttribute("usuarioForm", form);
        cargarFormulario(model, true, false);
        return "admin/usuario-form";
    }

    @PostMapping
    public String crear(@Valid @ModelAttribute("usuarioForm") UsuarioAdminForm form,
                        BindingResult result,
                        Model model,
                        RedirectAttributes flash) {
        validarClave(form, result, true);
        Set<Rol> roles = validarDatos(form, result, null);

        if (result.hasErrors()) {
            cargarFormulario(model, true, false);
            return "admin/usuario-form";
        }

        Usuario usuario = new Usuario();
        copiarDatos(form, usuario, roles);
        usuario.setPasswordHash(passwordEncoder.encode(form.getClave()));
        usuario.setActivo(true);

        try {
            usuarioRepository.save(usuario);
        } catch (DataIntegrityViolationException e) {
            result.rejectValue("nombreUsuario", "duplicado", "El usuario o el correo ya están registrados");
            cargarFormulario(model, true, false);
            return "admin/usuario-form";
        }
        flash.addFlashAttribute("exito", "Usuario creado correctamente.");
        return "redirect:/admin/usuarios";
    }

    // ------------------------------------------------------------ editar

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model, Principal principal) {
        Usuario usuario = buscar(id);
        UsuarioAdminForm form = new UsuarioAdminForm();
        form.setId(usuario.getId());
        form.setNombreCompleto(usuario.getNombreCompleto());
        form.setNombreUsuario(usuario.getNombreUsuario());
        form.setCorreo(usuario.getCorreo());
        usuario.getRoles().forEach(r -> form.getRoles().add(r.getNombreRol()));
        model.addAttribute("usuarioForm", form);
        cargarFormulario(model, false, esElMismo(usuario, principal));
        return "admin/usuario-form";
    }

    @PostMapping("/{id}")
    public String actualizar(@PathVariable Long id,
                             @Valid @ModelAttribute("usuarioForm") UsuarioAdminForm form,
                             BindingResult result,
                             Model model,
                             Principal principal,
                             RedirectAttributes flash) {
        Usuario usuario = buscar(id);
        form.setId(id); // el id manda la URL, no el formulario
        boolean esMismo = esElMismo(usuario, principal);

        validarClave(form, result, false);
        Set<Rol> roles = validarDatos(form, result, id);

        if (esMismo) {
            // Evita que el Administrador se deje sin acceso a su propia cuenta
            if (!form.getNombreUsuario().equals(usuario.getNombreUsuario())) {
                result.rejectValue("nombreUsuario", "propio",
                        "No puedes cambiar tu propio nombre de usuario mientras estás en sesión");
            }
            if (!form.getRoles().contains(Rol.ADMINISTRADOR)) {
                result.rejectValue("roles", "propio", "No puedes quitarte el rol de Administrador");
            }
        }

        if (result.hasErrors()) {
            cargarFormulario(model, false, esMismo);
            return "admin/usuario-form";
        }

        copiarDatos(form, usuario, roles);
        if (form.getClave() != null && !form.getClave().isBlank()) {
            usuario.setPasswordHash(passwordEncoder.encode(form.getClave()));
            usuario.setDebeCambiarClave(false);
            usuario.limpiarToken();
        }

        try {
            usuarioRepository.save(usuario);
        } catch (DataIntegrityViolationException e) {
            result.rejectValue("nombreUsuario", "duplicado", "El usuario o el correo ya están registrados");
            cargarFormulario(model, false, esMismo);
            return "admin/usuario-form";
        }
        flash.addFlashAttribute("exito", "Usuario actualizado correctamente.");
        return "redirect:/admin/usuarios";
    }

    // ------------------------------------------------------------ inactivar / activar

    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Long id, Principal principal, RedirectAttributes flash) {
        Usuario usuario = buscar(id);
        if (esElMismo(usuario, principal)) {
            flash.addFlashAttribute("error", "No puedes inactivar tu propia cuenta.");
            return "redirect:/admin/usuarios";
        }
        usuario.setActivo(!usuario.isActivo());
        usuarioRepository.save(usuario);
        flash.addFlashAttribute("exito", usuario.isActivo()
                ? "Usuario activado."
                : "Usuario inactivado. Ya no podrá iniciar sesión.");
        return "redirect:/admin/usuarios";
    }

    // ------------------------------------------------------------ auxiliares

    private Usuario buscar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private boolean esElMismo(Usuario usuario, Principal principal) {
        return usuario.getNombreUsuario().equals(principal.getName());
    }

    private void cargarFormulario(Model model, boolean esNuevo, boolean esMismo) {
        model.addAttribute("todosRoles", rolRepository.findAll(Sort.by("id")));
        model.addAttribute("esNuevo", esNuevo);
        model.addAttribute("esMismo", esMismo);
    }

    /** Crear: la clave es obligatoria. Editar: vacía = no se cambia. Siempre entre 8 y 72 si se escribe. */
    private void validarClave(UsuarioAdminForm form, BindingResult result, boolean obligatoria) {
        String clave = form.getClave();
        boolean vacia = clave == null || clave.isBlank();
        if (vacia && obligatoria) {
            result.rejectValue("clave", "requerida", "La contraseña es obligatoria");
        } else if (!vacia && (clave.length() < 8 || clave.length() > 72)) {
            result.rejectValue("clave", "tamano", "La contraseña debe tener entre 8 y 72 caracteres");
        }
    }

    /** Verifica duplicados (excluyendo al propio usuario al editar) y convierte los roles marcados. */
    private Set<Rol> validarDatos(UsuarioAdminForm form, BindingResult result, Long idActual) {
        if (!result.hasFieldErrors("correo")) {
            usuarioRepository.findByCorreo(form.getCorreo())
                    .filter(u -> !u.getId().equals(idActual))
                    .ifPresent(u -> result.rejectValue("correo", "duplicado", "El correo ya está registrado"));
        }
        if (!result.hasFieldErrors("nombreUsuario")) {
            usuarioRepository.findByNombreUsuario(form.getNombreUsuario())
                    .filter(u -> !u.getId().equals(idActual))
                    .ifPresent(u -> result.rejectValue("nombreUsuario", "duplicado",
                            "El nombre de usuario ya está en uso"));
        }

        Set<Rol> roles = new HashSet<>();
        List<String> nombres = form.getRoles();
        if (nombres.isEmpty()) {
            result.rejectValue("roles", "vacio", "Selecciona al menos un rol");
        }
        for (String nombre : nombres) {
            Rol rol = rolRepository.findByNombreRol(nombre).orElse(null);
            if (rol == null) {
                result.rejectValue("roles", "invalido", "Rol no válido");
                break;
            }
            roles.add(rol);
        }
        return roles;
    }

    private void copiarDatos(UsuarioAdminForm form, Usuario usuario, Set<Rol> roles) {
        usuario.setNombreCompleto(form.getNombreCompleto());
        usuario.setNombreUsuario(form.getNombreUsuario());
        usuario.setCorreo(form.getCorreo());
        usuario.getRoles().clear();
        usuario.getRoles().addAll(roles);
    }
}
