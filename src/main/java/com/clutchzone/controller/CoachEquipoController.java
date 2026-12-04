package com.clutchzone.controller;

import com.clutchzone.dto.EstadisticaJugador;
import com.clutchzone.form.EquipoForm;
import com.clutchzone.model.Equipo;
import com.clutchzone.model.EstadoPartida;
import com.clutchzone.model.MiembroEquipo;
import com.clutchzone.model.ResultadoParticipacion;
import com.clutchzone.model.Rol;
import com.clutchzone.model.Usuario;
import com.clutchzone.model.Videojuego;
import com.clutchzone.repository.EquipoRepository;
import com.clutchzone.repository.MiembroEquipoRepository;
import com.clutchzone.repository.ParticipacionPartidaRepository;
import com.clutchzone.repository.UsuarioRepository;
import com.clutchzone.repository.VideojuegoRepository;
import jakarta.validation.Valid;
import java.security.Principal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Equipos del Coach y gestión de miembros (SDD-12). Solo rol COACH (ver SecurityConfig).
 * Sin capa Service: el controlador usa directamente los repositorios JPA.
 */
@Controller
@RequestMapping("/coach/equipos")
public class CoachEquipoController {

    private final EquipoRepository equipoRepository;
    private final MiembroEquipoRepository miembroRepository;
    private final VideojuegoRepository videojuegoRepository;
    private final UsuarioRepository usuarioRepository;
    private final ParticipacionPartidaRepository participacionRepository;

    public CoachEquipoController(EquipoRepository equipoRepository,
                                 MiembroEquipoRepository miembroRepository,
                                 VideojuegoRepository videojuegoRepository,
                                 UsuarioRepository usuarioRepository,
                                 ParticipacionPartidaRepository participacionRepository) {
        this.participacionRepository = participacionRepository;
        this.equipoRepository = equipoRepository;
        this.miembroRepository = miembroRepository;
        this.videojuegoRepository = videojuegoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // ------------------------------------------------------------ listar

    @GetMapping
    public String listar(Principal principal, Model model) {
        List<Equipo> equipos = equipoRepository.findByCoachOrderByNombreAsc(coach(principal));
        Map<Long, Long> activos = new HashMap<>();
        for (Equipo e : equipos) {
            activos.put(e.getId(), miembroRepository.countByEquipoAndActivoTrue(e));
        }
        model.addAttribute("equipos", equipos);
        model.addAttribute("activos", activos);
        return "coach/equipos";
    }

    // ------------------------------------------------------------ crear

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("equipoForm", new EquipoForm());
        model.addAttribute("videojuegos", videojuegoRepository.findByActivoTrueOrderByNombreAsc());
        return "coach/equipo-form";
    }

    @PostMapping
    public String crear(@Valid @ModelAttribute("equipoForm") EquipoForm form,
                        BindingResult result,
                        Principal principal,
                        Model model,
                        RedirectAttributes flash) {
        Videojuego videojuego = null;
        if (form.getVideojuegoId() != null) {
            videojuego = videojuegoRepository.findById(form.getVideojuegoId()).orElse(null);
            if (videojuego == null || !videojuego.isActivo()) {
                result.rejectValue("videojuegoId", "invalido", "Selecciona un videojuego activo");
            }
        }
        if (videojuego != null && !result.hasFieldErrors("nombre")
                && equipoRepository.existsByNombreAndVideojuego(form.getNombre(), videojuego)) {
            result.rejectValue("nombre", "duplicado", "Ya existe un equipo con ese nombre en este videojuego");
        }
        if (result.hasErrors()) {
            model.addAttribute("videojuegos", videojuegoRepository.findByActivoTrueOrderByNombreAsc());
            return "coach/equipo-form";
        }

        Equipo equipo = new Equipo();
        equipo.setNombre(form.getNombre());
        equipo.setVideojuego(videojuego);
        equipo.setCoach(coach(principal));
        try {
            equipoRepository.save(equipo);
        } catch (DataIntegrityViolationException e) {
            result.rejectValue("nombre", "duplicado", "Ya existe un equipo con ese nombre en este videojuego");
            model.addAttribute("videojuegos", videojuegoRepository.findByActivoTrueOrderByNombreAsc());
            return "coach/equipo-form";
        }
        flash.addFlashAttribute("exito", "Equipo creado. Ahora agrega a sus jugadores.");
        return "redirect:/coach/equipos/" + equipo.getId();
    }

    // ------------------------------------------------------------ detalle y miembros

    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, Principal principal, Model model) {
        Equipo equipo = propio(id, principal);
        List<MiembroEquipo> miembros = miembroRepository.findByEquipoAndActivoTrueOrderByJugadorNombreUsuarioAsc(equipo);
        int requeridos = equipo.getVideojuego().getJugadoresPorEquipo();
        model.addAttribute("equipo", equipo);
        model.addAttribute("miembros", miembros);
        model.addAttribute("requeridos", requeridos);
        model.addAttribute("diferencia", requeridos - miembros.size()); // >0 faltan, <0 sobran

        // SDD-26: rendimiento de cada miembro activo, en el videojuego del equipo (JPQL)
        List<Usuario> jugadores = new ArrayList<>();
        for (MiembroEquipo m : miembros) {
            jugadores.add(m.getJugador());
        }
        Map<Long, EstadisticaJugador> porJugador = new HashMap<>();
        if (!jugadores.isEmpty()) {
            participacionRepository.estadisticasDeJugadores(jugadores, equipo.getVideojuego(),
                    EstadoPartida.JUGADA, ResultadoParticipacion.VICTORIA)
                    .forEach(e -> porJugador.put(e.idJugador(), e));
        }
        List<EstadisticaJugador> rendimiento = new ArrayList<>();
        for (Usuario j : jugadores) {
            rendimiento.add(porJugador.getOrDefault(j.getId(),
                    new EstadisticaJugador(j.getId(), j.getNombreUsuario(), 0L, 0L, 0L)));
        }
        model.addAttribute("rendimiento", rendimiento);
        return "coach/equipo-detalle";
    }

    @PostMapping("/{id}/miembros")
    @Transactional
    public String agregarMiembro(@PathVariable Long id,
                                 @RequestParam("nombreUsuario") String nombreUsuario,
                                 Principal principal,
                                 RedirectAttributes flash) {
        Equipo equipo = propio(id, principal);
        String destino = "redirect:/coach/equipos/" + id;
        String nombre = nombreUsuario == null ? "" : nombreUsuario.trim();

        if (nombre.isEmpty()) {
            flash.addFlashAttribute("error", "Escribe el nombre de usuario del jugador.");
            return destino;
        }
        Optional<Usuario> encontrado = usuarioRepository.findByNombreUsuario(nombre);
        if (encontrado.isEmpty() || !encontrado.get().isActivo() || !encontrado.get().tieneRol(Rol.JUGADOR)) {
            flash.addFlashAttribute("error", "No existe un jugador activo con el usuario «" + nombre + "».");
            return destino;
        }
        Usuario jugador = encontrado.get();

        Optional<MiembroEquipo> previo = miembroRepository.findByEquipoAndJugador(equipo, jugador);
        if (previo.isPresent() && previo.get().isActivo()) {
            flash.addFlashAttribute("error", "«" + nombre + "» ya es miembro de este equipo.");
            return destino;
        }

        // Regla de SDD-12: un jugador solo puede estar en un equipo activo por videojuego
        if (miembroRepository.contarEnOtroEquipoDelJuego(jugador, equipo.getVideojuego(), equipo.getId()) > 0) {
            flash.addFlashAttribute("error", "«" + nombre + "» ya está asignado a otro equipo de "
                    + equipo.getVideojuego().getNombre() + ".");
            return destino;
        }

        MiembroEquipo miembro = previo.orElseGet(MiembroEquipo::new);
        miembro.setEquipo(equipo);
        miembro.setJugador(jugador);
        miembro.setActivo(true);                       // reactiva si había sido retirado
        miembro.setFechaIngreso(LocalDateTime.now());
        miembroRepository.save(miembro);

        flash.addFlashAttribute("exito", "«" + nombre + "» fue agregado al equipo.");
        return destino;
    }

    @PostMapping("/{id}/miembros/{miembroId}/retirar")
    public String retirarMiembro(@PathVariable Long id,
                                 @PathVariable Long miembroId,
                                 Principal principal,
                                 RedirectAttributes flash) {
        Equipo equipo = propio(id, principal);
        MiembroEquipo miembro = miembroRepository.findById(miembroId)
                .filter(m -> m.getEquipo().getId().equals(equipo.getId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        miembro.setActivo(false); // se desactiva, no se borra (se conserva el historial)
        miembroRepository.save(miembro);
        flash.addFlashAttribute("exito", "Jugador retirado del equipo.");
        return "redirect:/coach/equipos/" + id;
    }

    // ------------------------------------------------------------ auxiliares

    private Usuario coach(Principal principal) {
        return usuarioRepository.findByNombreUsuario(principal.getName()).orElseThrow();
    }

    /** El equipo solo se muestra y modifica a su Coach; a otro Coach le responde 403. */
    private Equipo propio(Long id, Principal principal) {
        Equipo equipo = equipoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!equipo.getCoach().getNombreUsuario().equals(principal.getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return equipo;
    }
}
