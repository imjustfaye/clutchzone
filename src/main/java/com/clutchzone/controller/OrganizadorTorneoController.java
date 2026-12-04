package com.clutchzone.controller;

import com.clutchzone.form.TorneoForm;
import com.clutchzone.model.EstadoTorneo;
import com.clutchzone.model.Modalidad;
import com.clutchzone.model.Torneo;
import com.clutchzone.model.Usuario;
import com.clutchzone.model.Videojuego;
import com.clutchzone.repository.TorneoRepository;
import com.clutchzone.repository.UsuarioRepository;
import com.clutchzone.repository.VideojuegoRepository;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.http.HttpStatus;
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
 * CRUD de torneos del Organizador y apertura de inscripciones (SDD-11).
 * Sin capa Service: el controlador usa directamente los repositorios JPA.
 * Solo el Organizador dueño del torneo puede modificarlo, y solo mientras esté en BORRADOR.
 */
@Controller
@RequestMapping("/organizador/torneos")
public class OrganizadorTorneoController {

    private final TorneoRepository torneoRepository;
    private final VideojuegoRepository videojuegoRepository;
    private final UsuarioRepository usuarioRepository;

    public OrganizadorTorneoController(TorneoRepository torneoRepository,
                                       VideojuegoRepository videojuegoRepository,
                                       UsuarioRepository usuarioRepository) {
        this.torneoRepository = torneoRepository;
        this.videojuegoRepository = videojuegoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // ------------------------------------------------------------ consultar

    @GetMapping
    public String listar(Principal principal, Model model) {
        model.addAttribute("torneos",
                torneoRepository.findByOrganizadorOrderByFechaInicioDesc(organizador(principal)));
        return "organizador/torneos";
    }

    // ------------------------------------------------------------ crear

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("torneoForm", new TorneoForm());
        cargarFormulario(model, true, null);
        return "organizador/torneo-form";
    }

    @PostMapping
    public String crear(@Valid @ModelAttribute("torneoForm") TorneoForm form,
                        BindingResult result,
                        Principal principal,
                        Model model,
                        RedirectAttributes flash) {
        Videojuego videojuego = validar(form, result);
        if (result.hasErrors()) {
            cargarFormulario(model, true, null);
            return "organizador/torneo-form";
        }

        Torneo torneo = new Torneo();
        copiar(form, torneo, videojuego);
        torneo.setOrganizador(organizador(principal));
        torneo.setEstado(EstadoTorneo.BORRADOR); // siempre nace en BORRADOR
        torneoRepository.save(torneo);

        flash.addFlashAttribute("exito", "Torneo creado en estado Borrador.");
        return "redirect:/organizador/torneos";
    }

    // ------------------------------------------------------------ editar

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Principal principal, Model model, RedirectAttributes flash) {
        Torneo torneo = propio(id, principal);
        if (torneo.getEstado() != EstadoTorneo.BORRADOR) {
            flash.addFlashAttribute("error", "Solo se puede editar un torneo en estado Borrador.");
            return "redirect:/organizador/torneos";
        }
        TorneoForm form = new TorneoForm();
        form.setNombre(torneo.getNombre());
        form.setVideojuegoId(torneo.getVideojuego().getId());
        form.setModalidad(torneo.getModalidad());
        form.setCuposMaximos(torneo.getCuposMaximos());
        form.setFechaInicio(torneo.getFechaInicio());
        form.setFechaFin(torneo.getFechaFin());
        form.setPremio(torneo.getPremio());
        model.addAttribute("torneoForm", form);
        cargarFormulario(model, false, id);
        return "organizador/torneo-form";
    }

    @PostMapping("/{id}")
    public String actualizar(@PathVariable Long id,
                             @Valid @ModelAttribute("torneoForm") TorneoForm form,
                             BindingResult result,
                             Principal principal,
                             Model model,
                             RedirectAttributes flash) {
        Torneo torneo = propio(id, principal);
        if (torneo.getEstado() != EstadoTorneo.BORRADOR) {
            flash.addFlashAttribute("error", "Solo se puede editar un torneo en estado Borrador.");
            return "redirect:/organizador/torneos";
        }
        Videojuego videojuego = validar(form, result);
        if (result.hasErrors()) {
            cargarFormulario(model, false, id);
            return "organizador/torneo-form";
        }

        copiar(form, torneo, videojuego);
        torneoRepository.save(torneo);
        flash.addFlashAttribute("exito", "Torneo actualizado correctamente.");
        return "redirect:/organizador/torneos";
    }

    // ------------------------------------------------------------ abrir inscripciones

    @PostMapping("/{id}/abrir-inscripciones")
    public String abrirInscripciones(@PathVariable Long id, Principal principal, RedirectAttributes flash) {
        Torneo torneo = propio(id, principal);
        if (torneo.getEstado() != EstadoTorneo.BORRADOR) {
            flash.addFlashAttribute("error", "Solo se pueden abrir las inscripciones de un torneo en Borrador.");
            return "redirect:/organizador/torneos";
        }
        torneo.setEstado(EstadoTorneo.INSCRIPCIONES);
        torneoRepository.save(torneo);
        flash.addFlashAttribute("exito", "Inscripciones abiertas para «" + torneo.getNombre() + "».");
        return "redirect:/organizador/torneos";
    }

    // ------------------------------------------------------------ eliminar

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Long id, Principal principal, RedirectAttributes flash) {
        Torneo torneo = propio(id, principal);
        if (torneo.getEstado() != EstadoTorneo.BORRADOR) {
            flash.addFlashAttribute("error", "Solo se puede eliminar un torneo en estado Borrador.");
            return "redirect:/organizador/torneos";
        }
        torneoRepository.delete(torneo);
        flash.addFlashAttribute("exito", "Torneo eliminado.");
        return "redirect:/organizador/torneos";
    }

    // ------------------------------------------------------------ auxiliares

    private Usuario organizador(Principal principal) {
        return usuarioRepository.findByNombreUsuario(principal.getName()).orElseThrow();
    }

    /** Devuelve el torneo solo si pertenece al Organizador en sesión; si no, 404 o 403. */
    private Torneo propio(Long id, Principal principal) {
        Torneo torneo = torneoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!torneo.getOrganizador().getNombreUsuario().equals(principal.getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return torneo;
    }

    /** Valida el videojuego activo y que la fecha de fin sea posterior a la de inicio. */
    private Videojuego validar(TorneoForm form, BindingResult result) {
        Videojuego videojuego = null;
        if (form.getVideojuegoId() != null) {
            videojuego = videojuegoRepository.findById(form.getVideojuegoId()).orElse(null);
            if (videojuego == null || !videojuego.isActivo()) {
                result.rejectValue("videojuegoId", "invalido", "Selecciona un videojuego activo");
            }
        }
        if (form.getFechaInicio() != null && form.getFechaFin() != null
                && !form.getFechaFin().isAfter(form.getFechaInicio())) {
            result.rejectValue("fechaFin", "fechas", "La fecha de fin debe ser posterior a la de inicio");
        }
        return videojuego;
    }

    private void copiar(TorneoForm form, Torneo torneo, Videojuego videojuego) {
        torneo.setNombre(form.getNombre());
        torneo.setVideojuego(videojuego);
        torneo.setModalidad(form.getModalidad());
        torneo.setCuposMaximos(form.getCuposMaximos());
        torneo.setFechaInicio(form.getFechaInicio());
        torneo.setFechaFin(form.getFechaFin());
        torneo.setPremio(form.getPremio());
    }

    private void cargarFormulario(Model model, boolean esNuevo, Long id) {
        model.addAttribute("esNuevo", esNuevo);
        model.addAttribute("torneoId", id);
        model.addAttribute("videojuegos", videojuegoRepository.findByActivoTrueOrderByNombreAsc());
        model.addAttribute("modalidades", Modalidad.values());
    }
}
