package com.clutchzone.controller;

import com.clutchzone.model.Videojuego;
import com.clutchzone.repository.VideojuegoRepository;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * CRUD del catálogo de videojuegos (SDD-09). Solo ADMINISTRADOR (ver SecurityConfig).
 * Sin capa Service: el controlador invoca directamente al repositorio JPA.
 * Regla: un juego con torneos o equipos asociados no se elimina, solo se desactiva.
 */
@Controller
@RequestMapping("/admin/videojuegos")
public class AdminVideojuegoController {

    private final VideojuegoRepository videojuegoRepository;

    public AdminVideojuegoController(VideojuegoRepository videojuegoRepository) {
        this.videojuegoRepository = videojuegoRepository;
    }

    /** El id y el estado nunca se toman del formulario (evita modificar otro registro). */
    @InitBinder("videojuego")
    public void protegerCampos(WebDataBinder binder) {
        binder.setDisallowedFields("id", "activo");
    }

    // ------------------------------------------------------------ consultar

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("videojuegos", videojuegoRepository.findAll(Sort.by("nombre")));
        return "admin/videojuegos";
    }

    // ------------------------------------------------------------ crear

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        Videojuego v = new Videojuego();
        v.setJugadoresPorEquipo(5);
        model.addAttribute("videojuego", v);
        model.addAttribute("esNuevo", true);
        return "admin/videojuego-form";
    }

    @PostMapping
    public String crear(@Valid @ModelAttribute("videojuego") Videojuego videojuego,
                        BindingResult result,
                        Model model,
                        RedirectAttributes flash) {
        normalizar(videojuego);
        if (!result.hasFieldErrors("nombre") && videojuegoRepository.existsByNombre(videojuego.getNombre())) {
            result.rejectValue("nombre", "duplicado", "Ya existe un videojuego con ese nombre");
        }
        if (result.hasErrors()) {
            model.addAttribute("esNuevo", true);
            return "admin/videojuego-form";
        }

        videojuego.setActivo(true);
        try {
            videojuegoRepository.save(videojuego);
        } catch (DataIntegrityViolationException e) {
            result.rejectValue("nombre", "duplicado", "Ya existe un videojuego con ese nombre");
            model.addAttribute("esNuevo", true);
            return "admin/videojuego-form";
        }
        flash.addFlashAttribute("exito", "Videojuego creado correctamente.");
        return "redirect:/admin/videojuegos";
    }

    // ------------------------------------------------------------ editar

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("videojuego", buscar(id));
        model.addAttribute("esNuevo", false);
        return "admin/videojuego-form";
    }

    @PostMapping("/{id}")
    public String actualizar(@PathVariable Long id,
                             @Valid @ModelAttribute("videojuego") Videojuego formulario,
                             BindingResult result,
                             Model model,
                             RedirectAttributes flash) {
        Videojuego existente = buscar(id);
        normalizar(formulario);

        if (!result.hasFieldErrors("nombre")) {
            videojuegoRepository.findByNombre(formulario.getNombre())
                    .filter(v -> !v.getId().equals(id))
                    .ifPresent(v -> result.rejectValue("nombre", "duplicado",
                            "Ya existe un videojuego con ese nombre"));
        }
        if (result.hasErrors()) {
            formulario.setId(id); // para que la vista reconstruya la URL del formulario
            model.addAttribute("esNuevo", false);
            return "admin/videojuego-form";
        }

        // Se copian solo los campos editables sobre el registro existente
        existente.setNombre(formulario.getNombre());
        existente.setGenero(formulario.getGenero());
        existente.setPlataforma(formulario.getPlataforma());
        existente.setJugadoresPorEquipo(formulario.getJugadoresPorEquipo());
        try {
            videojuegoRepository.save(existente);
        } catch (DataIntegrityViolationException e) {
            result.rejectValue("nombre", "duplicado", "Ya existe un videojuego con ese nombre");
            formulario.setId(id);
            model.addAttribute("esNuevo", false);
            return "admin/videojuego-form";
        }
        flash.addFlashAttribute("exito", "Videojuego actualizado correctamente.");
        return "redirect:/admin/videojuegos";
    }

    // ------------------------------------------------------------ desactivar / activar

    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Long id, RedirectAttributes flash) {
        Videojuego v = buscar(id);
        v.setActivo(!v.isActivo());
        videojuegoRepository.save(v);
        flash.addFlashAttribute("exito", v.isActivo()
                ? "Videojuego activado."
                : "Videojuego desactivado. Ya no aparece al crear torneos o equipos, pero se conserva su historial.");
        return "redirect:/admin/videojuegos";
    }

    // ------------------------------------------------------------ eliminar

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Long id, RedirectAttributes flash) {
        Videojuego v = buscar(id);

        long torneos = videojuegoRepository.contarTorneos(id);
        long equipos = videojuegoRepository.contarEquipos(id);
        if (torneos > 0 || equipos > 0) {
            flash.addFlashAttribute("error", "No se puede eliminar «" + v.getNombre() + "»: tiene "
                    + torneos + " torneo(s) y " + equipos + " equipo(s) asociados. "
                    + "Puedes desactivarlo para conservar su historial.");
            return "redirect:/admin/videojuegos";
        }

        try {
            videojuegoRepository.delete(v);
        } catch (DataIntegrityViolationException e) {
            flash.addFlashAttribute("error", "No se puede eliminar «" + v.getNombre()
                    + "» porque tiene datos asociados. Puedes desactivarlo.");
            return "redirect:/admin/videojuegos";
        }
        flash.addFlashAttribute("exito", "Videojuego eliminado.");
        return "redirect:/admin/videojuegos";
    }

    // ------------------------------------------------------------ auxiliares

    private Videojuego buscar(Long id) {
        return videojuegoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private void normalizar(Videojuego v) {
        if (v.getNombre() != null) v.setNombre(v.getNombre().trim());
        if (v.getGenero() != null) v.setGenero(v.getGenero().trim());
        if (v.getPlataforma() != null) v.setPlataforma(v.getPlataforma().trim());
    }
}
