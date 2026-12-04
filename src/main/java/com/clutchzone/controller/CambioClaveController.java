package com.clutchzone.controller;

import com.clutchzone.config.CambioClaveFilter;
import com.clutchzone.form.CambioClaveForm;
import com.clutchzone.model.Usuario;
import com.clutchzone.repository.UsuarioRepository;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Cambio de contraseña de un usuario autenticado (SDD-24). Es obligatorio, antes de entrar al
 * panel, para la cuenta de administrador de arranque (campo debe_cambiar_clave); para el resto
 * de usuarios es voluntario. Sin capa Service: usa directamente el repositorio JPA.
 */
@Controller
public class CambioClaveController {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public CambioClaveController(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/cambiar-clave")
    public String formulario(HttpSession session, Model model) {
        model.addAttribute("cambioClaveForm", new CambioClaveForm());
        model.addAttribute("obligatorio", Boolean.TRUE.equals(session.getAttribute(CambioClaveFilter.ATRIBUTO)));
        return "auth/cambiar-clave";
    }

    @PostMapping("/cambiar-clave")
    public String cambiar(@Valid @ModelAttribute("cambioClaveForm") CambioClaveForm form,
                          BindingResult result,
                          Principal principal,
                          HttpSession session,
                          Model model,
                          RedirectAttributes flash) {
        boolean obligatorio = Boolean.TRUE.equals(session.getAttribute(CambioClaveFilter.ATRIBUTO));
        Usuario usuario = usuarioRepository.findByNombreUsuario(principal.getName()).orElseThrow();

        if (!result.hasFieldErrors("clave") && !result.hasFieldErrors("confirmarClave")) {
            if (!form.getClave().equals(form.getConfirmarClave())) {
                result.rejectValue("confirmarClave", "noCoincide", "Las contraseñas no coinciden");
            } else if (passwordEncoder.matches(form.getClave(), usuario.getPasswordHash())) {
                // Evita "cambiar" la clave temporal por ella misma
                result.rejectValue("clave", "igual", "La nueva contraseña debe ser distinta a la actual");
            }
        }
        if (result.hasErrors()) {
            model.addAttribute("obligatorio", obligatorio);
            return "auth/cambiar-clave";
        }

        usuario.setPasswordHash(passwordEncoder.encode(form.getClave()));
        usuario.setDebeCambiarClave(false);
        usuario.limpiarToken(); // invalida cualquier enlace de recuperación pendiente
        usuarioRepository.save(usuario);
        session.removeAttribute(CambioClaveFilter.ATRIBUTO);

        flash.addFlashAttribute("exito", "Contraseña actualizada correctamente.");
        return "redirect:/";
    }
}
