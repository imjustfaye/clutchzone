package com.clutchzone.controller;

import com.clutchzone.form.RegistroForm;
import com.clutchzone.model.Rol;
import com.clutchzone.model.Usuario;
import com.clutchzone.repository.RolRepository;
import com.clutchzone.repository.UsuarioRepository;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Pantallas de acceso. El POST /login y /logout los procesa Spring Security (SDD-03).
 * Registro público (SDD-01 y SDD-02). Después se agregan /recuperar y /restablecer.
 * Sin capa Service: el controlador usa directamente los repositorios JPA.
 */
@Controller
public class AuthController {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthController(UsuarioRepository usuarioRepository,
                          RolRepository rolRepository,
                          PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/login")
    public String login() {
        return "auth/login";
    }

    @GetMapping("/registro")
    public String registroFormulario(Model model) {
        model.addAttribute("registroForm", new RegistroForm());
        return "auth/registro";
    }

    @PostMapping("/registro")
    public String registrar(@Valid @ModelAttribute("registroForm") RegistroForm form,
                            BindingResult result,
                            Model model,
                            RedirectAttributes flash) {

        // SDD-02: correo o nombre de usuario repetidos -> se cancela el registro
        if (!result.hasFieldErrors("correo") && usuarioRepository.existsByCorreo(form.getCorreo())) {
            rechazarRepetido(result, model, "correo", "El correo ya está registrado");
        }
        if (!result.hasFieldErrors("nombreUsuario")
                && usuarioRepository.existsByNombreUsuario(form.getNombreUsuario())) {
            rechazarRepetido(result, model, "nombreUsuario", "El nombre de usuario ya está en uso");
        }
        if (result.hasErrors()) {
            return "auth/registro";
        }

        Rol rolJugador = rolRepository.findByNombreRol(Rol.JUGADOR)
                .orElseThrow(() -> new IllegalStateException(
                        "No existe el rol JUGADOR. Revisa que data.sql se haya ejecutado."));

        Usuario usuario = new Usuario();
        usuario.setNombreCompleto(form.getNombreCompleto());
        usuario.setNombreUsuario(form.getNombreUsuario());
        usuario.setCorreo(form.getCorreo());
        usuario.setPasswordHash(passwordEncoder.encode(form.getClave()));
        usuario.setActivo(true);
        usuario.getRoles().add(rolJugador);

        try {
            usuarioRepository.save(usuario);
        } catch (DataIntegrityViolationException e) {
            // Dos registros simultáneos con el mismo dato: lo frena el UNIQUE de MySQL.
            result.rejectValue("nombreUsuario", "duplicado", "El usuario o el correo ya están registrados");
            model.addAttribute("error", "El usuario o el correo ya están registrados");
            return "auth/registro";
        }

        // Post/Redirect/Get (PRG)
        flash.addFlashAttribute("exito", "Cuenta creada correctamente. Ya puedes ingresar.");
        return "redirect:/login";
    }

    private void rechazarRepetido(BindingResult result, Model model, String campo, String mensaje) {
        result.rejectValue(campo, "duplicado", mensaje);
        // Alerta Bootstrap indicando el dato repetido (si ambos se repiten, se muestran los dos)
        Object previo = model.getAttribute("error");
        model.addAttribute("error", previo == null ? mensaje : previo + ". " + mensaje);
    }
}
