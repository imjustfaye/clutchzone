package com.clutchzone.controller;

import com.clutchzone.model.Equipo;
import com.clutchzone.model.EstadoInscripcion;
import com.clutchzone.model.EstadoTorneo;
import com.clutchzone.model.Inscripcion;
import com.clutchzone.model.Modalidad;
import com.clutchzone.model.Rol;
import com.clutchzone.model.Torneo;
import com.clutchzone.model.Usuario;
import com.clutchzone.repository.EquipoRepository;
import com.clutchzone.repository.InscripcionRepository;
import com.clutchzone.repository.MiembroEquipoRepository;
import com.clutchzone.repository.TorneoRepository;
import com.clutchzone.repository.UsuarioRepository;
import java.security.Principal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Torneos con inscripciones abiertas e inscripción individual (SDD-13).
 * El listado es público; inscribirse exige rol JUGADOR (ver SecurityConfig).
 * Sin capa Service: el controlador usa directamente los repositorios JPA.
 */
@Controller
public class TorneoController {

    private final TorneoRepository torneoRepository;
    private final InscripcionRepository inscripcionRepository;
    private final UsuarioRepository usuarioRepository;
    private final EquipoRepository equipoRepository;
    private final MiembroEquipoRepository miembroRepository;

    public TorneoController(TorneoRepository torneoRepository,
                            InscripcionRepository inscripcionRepository,
                            UsuarioRepository usuarioRepository,
                            EquipoRepository equipoRepository,
                            MiembroEquipoRepository miembroRepository) {
        this.torneoRepository = torneoRepository;
        this.inscripcionRepository = inscripcionRepository;
        this.usuarioRepository = usuarioRepository;
        this.equipoRepository = equipoRepository;
        this.miembroRepository = miembroRepository;
    }

    @GetMapping("/torneos")
    public String listar(Principal principal, Model model) {
        model.addAttribute("torneos", torneoRepository.findByEstadoOrderByFechaInicioAsc(EstadoTorneo.INSCRIPCIONES));

        // Si hay sesión, se marca en qué torneos ya está inscrito el usuario y con qué estado
        Map<Long, EstadoInscripcion> mias = new HashMap<>();
        // Datos para el Coach (SDD-14): sus equipos, cuántos jugadores activos tiene cada uno
        // y qué equipos suyos ya están inscritos en cada torneo
        List<Equipo> misEquipos = new ArrayList<>();
        Map<Long, Long> activosEquipo = new HashMap<>();
        Map<Long, List<Inscripcion>> equiposInscritos = new HashMap<>();

        if (principal != null) {
            Usuario usuario = usuarioRepository.findByNombreUsuario(principal.getName()).orElse(null);
            if (usuario != null) {
                inscripcionRepository.findByJugador(usuario)
                        .forEach(i -> mias.put(i.getTorneo().getId(), i.getEstado()));

                if (usuario.tieneRol(Rol.COACH)) {
                    misEquipos = equipoRepository.findByCoachOrderByNombreAsc(usuario);
                    for (Equipo e : misEquipos) {
                        activosEquipo.put(e.getId(), miembroRepository.countByEquipoAndActivoTrue(e));
                    }
                    if (!misEquipos.isEmpty()) {
                        for (Inscripcion i : inscripcionRepository.findByEquipoIn(misEquipos)) {
                            equiposInscritos.computeIfAbsent(i.getTorneo().getId(), k -> new ArrayList<>()).add(i);
                        }
                    }
                }
            }
        }
        model.addAttribute("mias", mias);
        model.addAttribute("misEquipos", misEquipos);
        model.addAttribute("activosEquipo", activosEquipo);
        model.addAttribute("equiposInscritos", equiposInscritos);
        return "torneos";
    }

    // Sin @Transactional: es un solo guardado, y así se puede atrapar el UNIQUE de la base.
    @PostMapping("/torneos/{id}/inscribirse")
    public String inscribirse(@PathVariable Long id, Principal principal, RedirectAttributes flash) {
        Torneo torneo = torneoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        Usuario jugador = usuarioRepository.findByNombreUsuario(principal.getName()).orElseThrow();

        if (torneo.getEstado() != EstadoTorneo.INSCRIPCIONES) {
            flash.addFlashAttribute("error", "Este torneo no tiene las inscripciones abiertas.");
            return "redirect:/torneos";
        }
        if (torneo.getModalidad() != Modalidad.INDIVIDUAL) {
            flash.addFlashAttribute("error",
                    "Este torneo es por equipos: la inscripción la hace el Coach de tu equipo.");
            return "redirect:/torneos";
        }
        if (inscripcionRepository.existsByTorneoAndJugador(torneo, jugador)) {
            flash.addFlashAttribute("error", "Ya tienes una inscripción en este torneo.");
            return "redirect:/torneos";
        }

        Inscripcion inscripcion = new Inscripcion();
        inscripcion.setTorneo(torneo);
        inscripcion.setJugador(jugador);
        inscripcion.setEstado(EstadoInscripcion.PENDIENTE);
        try {
            inscripcionRepository.save(inscripcion);
        } catch (DataIntegrityViolationException e) {
            // Doble clic o dos pestañas: lo frena el UNIQUE (id_torneo, id_jugador)
            flash.addFlashAttribute("error", "Ya tienes una inscripción en este torneo.");
            return "redirect:/torneos";
        }
        flash.addFlashAttribute("exito",
                "Inscripción enviada a «" + torneo.getNombre() + "». Queda pendiente de aprobación.");
        return "redirect:/torneos";
    }
}
