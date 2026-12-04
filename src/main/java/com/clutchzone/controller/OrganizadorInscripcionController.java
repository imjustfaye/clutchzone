package com.clutchzone.controller;

import com.clutchzone.model.EstadoInscripcion;
import com.clutchzone.model.EstadoTorneo;
import com.clutchzone.model.Inscripcion;
import com.clutchzone.model.Torneo;
import com.clutchzone.repository.InscripcionRepository;
import com.clutchzone.repository.TorneoRepository;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Aprobación o rechazo de inscripciones por el Organizador (SDD-15).
 * Sin capa Service: el controlador usa directamente los repositorios JPA.
 */
@Controller
@RequestMapping("/organizador/torneos/{torneoId}/inscripciones")
public class OrganizadorInscripcionController {

    private final TorneoRepository torneoRepository;
    private final InscripcionRepository inscripcionRepository;

    public OrganizadorInscripcionController(TorneoRepository torneoRepository,
                                            InscripcionRepository inscripcionRepository) {
        this.torneoRepository = torneoRepository;
        this.inscripcionRepository = inscripcionRepository;
    }

    @GetMapping
    public String listar(@PathVariable Long torneoId, Principal principal, Model model) {
        Torneo torneo = torneoPropio(torneoId, principal);
        model.addAttribute("torneo", torneo);
        model.addAttribute("inscripciones", inscripcionRepository.findByTorneoOrderByFechaRegistroAscIdAsc(torneo));
        model.addAttribute("aprobadas", inscripcionRepository.countByTorneoAndEstado(torneo, EstadoInscripcion.APROBADA));
        model.addAttribute("abierto", torneo.getEstado() == EstadoTorneo.INSCRIPCIONES);
        return "organizador/inscripciones";
    }

    @PostMapping("/{inscripcionId}/aprobar")
    @Transactional
    public String aprobar(@PathVariable Long torneoId,
                          @PathVariable Long inscripcionId,
                          Principal principal,
                          RedirectAttributes flash) {
        Torneo torneo = torneoPropio(torneoId, principal);
        Inscripcion inscripcion = inscripcionDelTorneo(inscripcionId, torneo);
        String destino = "redirect:/organizador/torneos/" + torneoId + "/inscripciones";

        if (torneo.getEstado() != EstadoTorneo.INSCRIPCIONES) {
            flash.addFlashAttribute("error", "Solo se pueden revisar inscripciones mientras el torneo está en Inscripciones.");
            return destino;
        }
        if (inscripcion.getEstado() == EstadoInscripcion.APROBADA) {
            flash.addFlashAttribute("info", "Esa inscripción ya estaba aprobada.");
            return destino;
        }

        // SDD-15: no se pueden aprobar más inscripciones que los cupos máximos
        long aprobadas = inscripcionRepository.countByTorneoAndEstado(torneo, EstadoInscripcion.APROBADA);
        if (aprobadas >= torneo.getCuposMaximos()) {
            flash.addFlashAttribute("error", "Cupos completos: ya hay " + aprobadas + " de "
                    + torneo.getCuposMaximos() + " inscripciones aprobadas.");
            return destino;
        }

        inscripcion.setEstado(EstadoInscripcion.APROBADA);
        inscripcionRepository.save(inscripcion);
        flash.addFlashAttribute("exito", "Inscripción aprobada.");
        return destino;
    }

    @PostMapping("/{inscripcionId}/rechazar")
    @Transactional
    public String rechazar(@PathVariable Long torneoId,
                           @PathVariable Long inscripcionId,
                           Principal principal,
                           RedirectAttributes flash) {
        Torneo torneo = torneoPropio(torneoId, principal);
        Inscripcion inscripcion = inscripcionDelTorneo(inscripcionId, torneo);
        String destino = "redirect:/organizador/torneos/" + torneoId + "/inscripciones";

        if (torneo.getEstado() != EstadoTorneo.INSCRIPCIONES) {
            flash.addFlashAttribute("error", "Solo se pueden revisar inscripciones mientras el torneo está en Inscripciones.");
            return destino;
        }
        if (inscripcion.getEstado() == EstadoInscripcion.RECHAZADA) {
            flash.addFlashAttribute("info", "Esa inscripción ya estaba rechazada.");
            return destino;
        }

        inscripcion.setEstado(EstadoInscripcion.RECHAZADA);
        inscripcionRepository.save(inscripcion);
        flash.addFlashAttribute("exito", "Inscripción rechazada.");
        return destino;
    }

    // ------------------------------------------------------------ auxiliares

    private Torneo torneoPropio(Long id, Principal principal) {
        Torneo torneo = torneoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!torneo.getOrganizador().getNombreUsuario().equals(principal.getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return torneo;
    }

    /** La inscripción debe pertenecer a ese torneo (evita tocar inscripciones de otro). */
    private Inscripcion inscripcionDelTorneo(Long inscripcionId, Torneo torneo) {
        return inscripcionRepository.findById(inscripcionId)
                .filter(i -> i.getTorneo().getId().equals(torneo.getId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
