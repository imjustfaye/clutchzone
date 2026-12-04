package com.clutchzone.controller;

import com.clutchzone.form.RecuperarForm;
import com.clutchzone.form.RestablecerForm;
import com.clutchzone.model.Usuario;
import com.clutchzone.repository.UsuarioRepository;
import jakarta.validation.Valid;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Recuperación de contraseña por correo (SDD-04 y SDD-05).
 * Sin capa Service: usa directamente UsuarioRepository y JavaMailSender.
 */
@Controller
public class RecuperacionController {

    private static final Logger log = LoggerFactory.getLogger(RecuperacionController.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;

    @Value("${app.base-url}")
    private String baseUrl;

    @Value("${app.mail.from}")
    private String remitente;

    @Value("${app.recuperacion.minutos-vigencia}")
    private long minutosVigencia;

    @Value("${app.mail.log-link}")
    private boolean registrarEnlace;

    public RecuperacionController(UsuarioRepository usuarioRepository,
                                  PasswordEncoder passwordEncoder,
                                  JavaMailSender mailSender) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
    }

    // ---------------------------------------------------------------- SDD-04

    @GetMapping("/recuperar")
    public String recuperarFormulario(Model model) {
        model.addAttribute("recuperarForm", new RecuperarForm());
        return "auth/recuperar";
    }

    @PostMapping("/recuperar")
    public String recuperar(@Valid @ModelAttribute("recuperarForm") RecuperarForm form,
                            BindingResult result,
                            RedirectAttributes flash,
                            Model model) {
        if (result.hasErrors()) {
            return "auth/recuperar";
        }

        Optional<Usuario> encontrado = usuarioRepository.findByCorreo(form.getCorreo());
        if (encontrado.isPresent() && encontrado.get().isActivo()) {
            Usuario usuario = encontrado.get();
            usuario.setTokenRecuperacion(generarToken());
            usuario.setTokenExpiracion(LocalDateTime.now().plusMinutes(minutosVigencia));
            usuarioRepository.save(usuario);

            String enlace = baseUrl + "/restablecer?token=" + usuario.getTokenRecuperacion();
            try {
                enviarCorreo(usuario, enlace);
            } catch (MailException e) {
                log.error("No se pudo enviar el correo de recuperación a {}: {}",
                        usuario.getCorreo(), e.getMessage());
                if (registrarEnlace) {
                    log.warn("[DEV] Enlace de restablecimiento: {}", enlace);
                }
                model.addAttribute("error",
                        "No pudimos enviar el correo en este momento. Intenta de nuevo más tarde.");
                return "auth/recuperar";
            }
            if (registrarEnlace) {
                log.warn("[DEV] Enlace de restablecimiento: {}", enlace);
            }
        }

        // Misma respuesta exista o no el correo: no se revela quién tiene cuenta.
        flash.addFlashAttribute("info",
                "Si el correo está registrado, te enviamos un enlace para restablecer tu contraseña. "
                + "Vence en " + minutosVigencia + " minutos.");
        return "redirect:/login";
    }

    // ---------------------------------------------------------------- SDD-05

    @GetMapping("/restablecer")
    public String restablecerFormulario(@RequestParam(name = "token", required = false) String token,
                                        Model model) {
        if (buscarTokenVigente(token).isEmpty()) {
            model.addAttribute("tokenInvalido", true);
            return "auth/restablecer";
        }
        RestablecerForm form = new RestablecerForm();
        form.setToken(token);
        model.addAttribute("restablecerForm", form);
        return "auth/restablecer";
    }

    @PostMapping("/restablecer")
    public String restablecer(@Valid @ModelAttribute("restablecerForm") RestablecerForm form,
                              BindingResult result,
                              Model model,
                              RedirectAttributes flash) {
        Optional<Usuario> encontrado = buscarTokenVigente(form.getToken());
        if (encontrado.isEmpty()) {
            // Enlace vencido o inválido: se rechaza el cambio
            model.addAttribute("tokenInvalido", true);
            return "auth/restablecer";
        }
        if (!result.hasFieldErrors("clave") && !result.hasFieldErrors("confirmarClave")
                && !form.getClave().equals(form.getConfirmarClave())) {
            result.rejectValue("confirmarClave", "noCoincide", "Las contraseñas no coinciden");
        }
        if (result.hasErrors()) {
            return "auth/restablecer";
        }

        Usuario usuario = encontrado.get();
        usuario.setPasswordHash(passwordEncoder.encode(form.getClave()));
        usuario.limpiarToken(); // el token queda nulo y no se puede reutilizar
        usuarioRepository.save(usuario);

        flash.addFlashAttribute("exito", "Contraseña actualizada. Ya puedes ingresar con la nueva.");
        return "redirect:/login";
    }

    // ---------------------------------------------------------------- auxiliares

    private Optional<Usuario> buscarTokenVigente(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        return usuarioRepository.findByTokenRecuperacion(token)
                .filter(Usuario::tokenVigente)
                .filter(Usuario::isActivo);
    }

    private String generarToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private void enviarCorreo(Usuario usuario, String enlace) {
        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setFrom(remitente);
        mensaje.setTo(usuario.getCorreo());
        mensaje.setSubject("ClutchZone: restablece tu contraseña");
        mensaje.setText("Hola " + usuario.getNombreCompleto() + ",\n\n"
                + "Recibimos una solicitud para restablecer tu contraseña en ClutchZone.\n"
                + "Abre este enlace (vence en " + minutosVigencia + " minutos):\n\n"
                + enlace + "\n\n"
                + "Si no fuiste tú, ignora este mensaje: tu contraseña no cambiará.\n");
        mailSender.send(mensaje);
    }
}
