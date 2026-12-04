package com.clutchzone.controller;

import com.clutchzone.model.Equipo;
import com.clutchzone.model.EstadoInscripcion;
import com.clutchzone.model.EstadoTorneo;
import com.clutchzone.model.Inscripcion;
import com.clutchzone.model.Modalidad;
import com.clutchzone.model.Torneo;
import com.clutchzone.repository.EquipoRepository;
import com.clutchzone.repository.InscripcionRepository;
import com.clutchzone.repository.MiembroEquipoRepository;
import com.clutchzone.repository.TorneoRepository;
import java.security.Principal;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Inscripción de un equipo en un torneo por equipos (SDD-14). Solo rol COACH (ver SecurityConfig).
 * Sin capa Service: el controlador usa directamente los repositorios JPA.
 */
@Controller
@RequestMapping("/coach/torneos")
public class CoachInscripcionController {

    private static final String DESTINO = "redirect:/torneos";

    private final TorneoRepository torneoRepository;
    private final EquipoRepository equipoRepository;
    private final MiembroEquipoRepository miembroRepository;
    private final InscripcionRepository inscripcionRepository;

    public CoachInscripcionController(TorneoRepository torneoRepository,
                                      EquipoRepository equipoRepository,
                                      MiembroEquipoRepository miembroRepository,
                                      InscripcionRepository inscripcionRepository) {
        this.torneoRepository = torneoRepository;
        this.equipoRepository = equipoRepository;
        this.miembroRepository = miembroRepository;
        this.inscripcionRepository = inscripcionRepository;
    }

    // Sin @Transactional: es un solo guardado, y así se puede atrapar el UNIQUE de la base.
    @PostMapping("/{torneoId}/inscribir")
    public String inscribirEquipo(@PathVariable Long torneoId,
                                  @RequestParam("equipoId") Long equipoId,
                                  Principal principal,
                                  RedirectAttributes flash) {
        Torneo torneo = torneoRepository.findById(torneoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        Equipo equipo = equipoRepository.findById(equipoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        // El equipo debe ser del Coach en sesión
        if (!equipo.getCoach().getNombreUsuario().equals(principal.getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        if (torneo.getModalidad() != Modalidad.POR_EQUIPOS) {
            return rechazar(flash, "Este torneo es individual: no admite equipos.");
        }
        if (torneo.getEstado() != EstadoTorneo.INSCRIPCIONES) {
            return rechazar(flash, "Este torneo no tiene las inscripciones abiertas.");
        }
        if (!equipo.isActivo()) {
            return rechazar(flash, "El equipo «" + equipo.getNombre() + "» está inactivo.");
        }

        // SDD-14: el videojuego del equipo debe coincidir con el del torneo
        if (!equipo.getVideojuego().getId().equals(torneo.getVideojuego().getId())) {
            return rechazar(flash, "El equipo «" + equipo.getNombre() + "» es de "
                    + equipo.getVideojuego().getNombre() + " y el torneo es de "
                    + torneo.getVideojuego().getNombre() + ": no coinciden.");
        }

        // SDD-14: exactamente los jugadores activos que exige el videojuego
        int requeridos = torneo.getVideojuego().getJugadoresPorEquipo();
        long activos = miembroRepository.countByEquipoAndActivoTrue(equipo);
        if (activos < requeridos) {
            long faltan = requeridos - activos;
            return rechazar(flash, "El equipo «" + equipo.getNombre() + "» tiene " + activos
                    + " jugador(es) activo(s) y el juego exige " + requeridos + ": falta(n) " + faltan + ".");
        }
        if (activos > requeridos) {
            long sobran = activos - requeridos;
            return rechazar(flash, "El equipo «" + equipo.getNombre() + "» tiene " + activos
                    + " jugador(es) activo(s) y el juego exige " + requeridos + ": sobra(n) " + sobran + ".");
        }

        if (inscripcionRepository.existsByTorneoAndEquipo(torneo, equipo)) {
            return rechazar(flash, "El equipo «" + equipo.getNombre() + "» ya está inscrito en este torneo.");
        }

        Inscripcion inscripcion = new Inscripcion();
        inscripcion.setTorneo(torneo);
        inscripcion.setEquipo(equipo);       // id_jugador queda nulo: es inscripción de equipo
        inscripcion.setEstado(EstadoInscripcion.PENDIENTE);
        try {
            inscripcionRepository.save(inscripcion);
        } catch (DataIntegrityViolationException e) {
            return rechazar(flash, "El equipo «" + equipo.getNombre() + "» ya está inscrito en este torneo.");
        }

        flash.addFlashAttribute("exito", "Equipo «" + equipo.getNombre() + "» inscrito en «"
                + torneo.getNombre() + "». Queda pendiente de aprobación.");
        return DESTINO;
    }

    private String rechazar(RedirectAttributes flash, String mensaje) {
        flash.addFlashAttribute("error", mensaje);
        return DESTINO;
    }
}
