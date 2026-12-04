package com.clutchzone.controller;

import com.clutchzone.model.Equipo;
import com.clutchzone.model.EstadoInscripcion;
import com.clutchzone.model.EstadoPartida;
import com.clutchzone.model.EstadoTorneo;
import com.clutchzone.model.Inscripcion;
import com.clutchzone.model.MiembroEquipo;
import com.clutchzone.model.Modalidad;
import com.clutchzone.model.Partida;
import com.clutchzone.model.ParticipacionPartida;
import com.clutchzone.model.ResultadoParticipacion;
import com.clutchzone.model.Torneo;
import com.clutchzone.model.Usuario;
import com.clutchzone.repository.InscripcionRepository;
import com.clutchzone.repository.MiembroEquipoRepository;
import com.clutchzone.repository.ParticipacionPartidaRepository;
import com.clutchzone.repository.PartidaRepository;
import com.clutchzone.repository.TorneoRepository;
import com.clutchzone.repository.UsuarioRepository;
import java.security.Principal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Llaves, inicio del torneo y registro de resultados (SDD-16 y SDD-17).
 * Sin capa Service: el controlador usa directamente los repositorios JPA y @Transactional.
 * Formato: eliminación directa. Una inscripción sin rival en una ronda recibe pase libre.
 */
@Controller
@RequestMapping("/organizador/torneos/{torneoId}")
public class OrganizadorPartidaController {

    private final TorneoRepository torneoRepository;
    private final InscripcionRepository inscripcionRepository;
    private final PartidaRepository partidaRepository;
    private final ParticipacionPartidaRepository participacionRepository;
    private final MiembroEquipoRepository miembroRepository;
    private final UsuarioRepository usuarioRepository;

    public OrganizadorPartidaController(TorneoRepository torneoRepository,
                                        InscripcionRepository inscripcionRepository,
                                        PartidaRepository partidaRepository,
                                        ParticipacionPartidaRepository participacionRepository,
                                        MiembroEquipoRepository miembroRepository,
                                        UsuarioRepository usuarioRepository) {
        this.torneoRepository = torneoRepository;
        this.inscripcionRepository = inscripcionRepository;
        this.partidaRepository = partidaRepository;
        this.participacionRepository = participacionRepository;
        this.miembroRepository = miembroRepository;
        this.usuarioRepository = usuarioRepository;
    }

    // =====================================================================
    // SDD-16: generación de llaves e inicio del torneo
    // =====================================================================

    @PostMapping("/iniciar")
    @Transactional
    public String iniciar(@PathVariable Long torneoId, Principal principal, RedirectAttributes flash) {
        Torneo torneo = torneoPropio(torneoId, principal);
        String volver = "redirect:/organizador/torneos";

        if (torneo.getEstado() != EstadoTorneo.INSCRIPCIONES) {
            flash.addFlashAttribute("error", "Solo se puede iniciar un torneo que está en Inscripciones.");
            return volver;
        }

        List<Inscripcion> aprobadas =
                new ArrayList<>(inscripcionRepository.findByTorneoAndEstado(torneo, EstadoInscripcion.APROBADA));
        if (aprobadas.size() < 2) {
            flash.addFlashAttribute("error",
                    "Se necesitan al menos 2 inscripciones aprobadas para iniciar (hay " + aprobadas.size() + ").");
            return volver;
        }

        // Torneos por equipos: cada equipo debe seguir completo al momento de iniciar
        if (torneo.getModalidad() == Modalidad.POR_EQUIPOS) {
            int requeridos = torneo.getVideojuego().getJugadoresPorEquipo();
            for (Inscripcion i : aprobadas) {
                long activos = miembroRepository.countByEquipoAndActivoTrue(i.getEquipo());
                if (activos != requeridos) {
                    flash.addFlashAttribute("error", "El equipo «" + i.getEquipo().getNombre() + "» tiene "
                            + activos + " jugador(es) activo(s) y el juego exige " + requeridos
                            + ". Pídele a su Coach que lo ajuste o rechaza su inscripción.");
                    return volver;
                }
            }
        }

        // Emparejamiento aleatorio de la ronda 1; si queda uno solo, tiene pase libre (no crea partida)
        Collections.shuffle(aprobadas);
        int partidas = 0;
        for (int i = 0; i + 1 < aprobadas.size(); i += 2) {
            crearPartida(torneo, 1, aprobadas.get(i), aprobadas.get(i + 1));
            partidas++;
        }
        boolean paseLibre = aprobadas.size() % 2 != 0;

        torneo.setEstado(EstadoTorneo.EN_CURSO);
        torneoRepository.save(torneo);

        flash.addFlashAttribute("exito", "Torneo iniciado: " + partidas + " partida(s) en la ronda 1"
                + (paseLibre ? " y 1 inscripción con pase libre." : "."));
        return "redirect:/organizador/torneos/" + torneoId + "/partidas";
    }

    // =====================================================================
    // Llaves del torneo
    // =====================================================================

    @GetMapping("/partidas")
    public String partidas(@PathVariable Long torneoId, Principal principal, Model model) {
        Torneo torneo = torneoPropio(torneoId, principal);
        List<Partida> todas = partidaRepository.findByTorneoOrderByRondaAscIdAsc(torneo);

        Map<Integer, List<Partida>> rondas = new LinkedHashMap<>();
        for (Partida p : todas) {
            rondas.computeIfAbsent(p.getRonda(), k -> new ArrayList<>()).add(p);
        }
        model.addAttribute("torneo", torneo);
        model.addAttribute("rondas", rondas);
        model.addAttribute("pasesLibres", pasesLibres(torneo, rondas));
        model.addAttribute("enCurso", torneo.getEstado() == EstadoTorneo.EN_CURSO);
        model.addAttribute("ultimaRonda", rondas.keySet().stream().mapToInt(Integer::intValue).max().orElse(0));
        model.addAttribute("campeon", campeon(torneo));
        return "organizador/partidas";
    }

    // =====================================================================
    // SDD-17: registro de resultado y participación individual
    // =====================================================================

    @GetMapping("/partidas/{partidaId}/resultado")
    public String resultadoFormulario(@PathVariable Long torneoId,
                                      @PathVariable Long partidaId,
                                      Principal principal,
                                      Model model,
                                      RedirectAttributes flash) {
        Torneo torneo = torneoPropio(torneoId, principal);
        Partida partida = partidaDelTorneo(partidaId, torneo);
        String error = motivoNoRegistrable(torneo, partida);
        if (error != null) {
            flash.addFlashAttribute("error", error);
            return "redirect:/organizador/torneos/" + torneoId + "/partidas";
        }
        cargarResultado(model, torneo, partida, new HashMap<>());
        return "organizador/resultado";
    }

    @PostMapping("/partidas/{partidaId}/resultado")
    @Transactional
    public String registrarResultado(@PathVariable Long torneoId,
                                     @PathVariable Long partidaId,
                                     @RequestParam Map<String, String> valores,
                                     Principal principal,
                                     Model model,
                                     RedirectAttributes flash) {
        Torneo torneo = torneoPropio(torneoId, principal);
        Partida partida = partidaDelTorneo(partidaId, torneo);
        String volver = "redirect:/organizador/torneos/" + torneoId + "/partidas";

        String noRegistrable = motivoNoRegistrable(torneo, partida);
        if (noRegistrable != null) {
            flash.addFlashAttribute("error", noRegistrable);
            return volver;
        }

        List<String> errores = new ArrayList<>();
        Integer puntajeA = entero(valores.get("puntajeA"), "Puntaje del lado A", errores);
        Integer puntajeB = entero(valores.get("puntajeB"), "Puntaje del lado B", errores);

        List<Usuario> jugadoresA = jugadoresDe(partida.getInscripcionA());
        List<Usuario> jugadoresB = jugadoresDe(partida.getInscripcionB());
        boolean porEquipos = torneo.getModalidad() == Modalidad.POR_EQUIPOS;

        // Puntajes individuales (solo en torneos por equipos; en individual es el puntaje del lado)
        Map<Long, Integer> individuales = new HashMap<>();
        if (porEquipos) {
            for (Usuario j : concatenar(jugadoresA, jugadoresB)) {
                Integer v = entero(valores.get("ind_" + j.getId()), "Puntaje de " + j.getNombreUsuario(), errores);
                if (v != null) individuales.put(j.getId(), v);
            }
        }

        // Eliminación directa: no se admite empate
        if (puntajeA != null && puntajeB != null && puntajeA.equals(puntajeB)) {
            errores.add("Los puntajes no pueden ser iguales: la eliminación directa exige un ganador.");
        }

        if (!errores.isEmpty()) {
            cargarResultado(model, torneo, partida, valores);
            model.addAttribute("error", String.join(" ", errores));
            return "organizador/resultado"; // no se guarda nada
        }

        boolean gana_A = puntajeA > puntajeB;
        Usuario organizador = usuarioRepository.findByNombreUsuario(principal.getName()).orElseThrow();

        partida.setPuntajeA(puntajeA);
        partida.setPuntajeB(puntajeB);
        partida.setGanador(gana_A ? partida.getInscripcionA() : partida.getInscripcionB());
        partida.setEstado(EstadoPartida.JUGADA);
        partida.setOrganizadorRegistro(organizador);
        if (partida.getFechaHora() == null) partida.setFechaHora(LocalDateTime.now());
        partidaRepository.save(partida);

        // Una ParticipacionPartida por jugador, con VICTORIA o DERROTA (misma transacción)
        List<ParticipacionPartida> participaciones = new ArrayList<>();
        for (Usuario j : jugadoresA) {
            participaciones.add(participacion(partida, j,
                    porEquipos ? individuales.get(j.getId()) : puntajeA, gana_A));
        }
        for (Usuario j : jugadoresB) {
            participaciones.add(participacion(partida, j,
                    porEquipos ? individuales.get(j.getId()) : puntajeB, !gana_A));
        }
        participacionRepository.saveAll(participaciones);

        String avance = avanzarRonda(torneo, partida.getRonda()); // SDD-18
        flash.addFlashAttribute("exito", "Resultado registrado: " + puntajeA + " a " + puntajeB
                + ". Ganador: " + nombre(partida.getGanador()) + "." + avance);
        return volver;
    }

    // =====================================================================
    // SDD-19: anulación de partida con motivo
    // =====================================================================

    @GetMapping("/partidas/{partidaId}/anular")
    public String anularFormulario(@PathVariable Long torneoId,
                                   @PathVariable Long partidaId,
                                   Principal principal,
                                   Model model,
                                   RedirectAttributes flash) {
        Torneo torneo = torneoPropio(torneoId, principal);
        Partida partida = partidaDelTorneo(partidaId, torneo);
        String error = motivoNoAnulable(torneo, partida);
        if (error != null) {
            flash.addFlashAttribute("error", error);
            return "redirect:/organizador/torneos/" + torneoId + "/partidas";
        }
        model.addAttribute("torneo", torneo);
        model.addAttribute("partida", partida);
        return "organizador/anular";
    }

    @PostMapping("/partidas/{partidaId}/anular")
    @Transactional
    public String anular(@PathVariable Long torneoId,
                         @PathVariable Long partidaId,
                         @RequestParam(name = "motivo", required = false) String motivo,
                         Principal principal,
                         Model model,
                         RedirectAttributes flash) {
        Torneo torneo = torneoPropio(torneoId, principal);
        Partida partida = partidaDelTorneo(partidaId, torneo);
        String volver = "redirect:/organizador/torneos/" + torneoId + "/partidas";

        String noAnulable = motivoNoAnulable(torneo, partida);
        if (noAnulable != null) {
            flash.addFlashAttribute("error", noAnulable);
            return volver;
        }
        String texto = motivo == null ? "" : motivo.trim();
        if (texto.isEmpty() || texto.length() > 255) {
            model.addAttribute("torneo", torneo);
            model.addAttribute("partida", partida);
            model.addAttribute("motivo", texto);
            model.addAttribute("error", texto.isEmpty()
                    ? "El motivo de la anulación es obligatorio."
                    : "El motivo no puede superar 255 caracteres.");
            return "organizador/anular";
        }

        // La partida queda ANULADA con su motivo: sus participaciones se conservan pero las
        // estadísticas (Sprint 3) la excluyen por su estado.
        partida.setEstado(EstadoPartida.ANULADA);
        partida.setMotivoAnulacion(texto);
        partida.setGanador(null);
        partidaRepository.save(partida);

        // Partida de reemplazo entre los mismos rivales
        crearPartida(torneo, partida.getRonda(), partida.getInscripcionA(), partida.getInscripcionB());

        flash.addFlashAttribute("exito", "Partida anulada. Se creó una partida de reemplazo programada.");
        return volver;
    }

    // =====================================================================
    // SDD-20: cierre del torneo y campeón
    // =====================================================================

    @PostMapping("/cerrar")
    @Transactional
    public String cerrar(@PathVariable Long torneoId, Principal principal, RedirectAttributes flash) {
        Torneo torneo = torneoPropio(torneoId, principal);
        String volver = "redirect:/organizador/torneos/" + torneoId + "/partidas";

        if (torneo.getEstado() != EstadoTorneo.EN_CURSO) {
            flash.addFlashAttribute("error", "Solo se puede cerrar un torneo en curso.");
            return volver;
        }
        Inscripcion campeon = campeon(torneo);
        if (campeon == null) {
            flash.addFlashAttribute("error", "Todavía no se puede cerrar: la partida final no ha sido jugada.");
            return volver;
        }
        torneo.setEstado(EstadoTorneo.FINALIZADO);
        torneoRepository.save(torneo);
        flash.addFlashAttribute("exito", "Torneo finalizado. Campeón: " + nombre(campeon) + ".");
        return volver;
    }

    // =====================================================================
    // Auxiliares
    // =====================================================================

    private Torneo torneoPropio(Long id, Principal principal) {
        Torneo torneo = torneoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!torneo.getOrganizador().getNombreUsuario().equals(principal.getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return torneo;
    }

    private Partida partidaDelTorneo(Long partidaId, Torneo torneo) {
        return partidaRepository.findById(partidaId)
                .filter(p -> p.getTorneo().getId().equals(torneo.getId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private void crearPartida(Torneo torneo, int ronda, Inscripcion a, Inscripcion b) {
        Partida p = new Partida();
        p.setTorneo(torneo);
        p.setRonda(ronda);
        p.setInscripcionA(a);
        p.setInscripcionB(b);
        p.setEstado(EstadoPartida.PROGRAMADA);
        partidaRepository.save(p);
    }

    /** null si se puede registrar; si no, el motivo. */
    private String motivoNoRegistrable(Torneo torneo, Partida partida) {
        if (torneo.getEstado() != EstadoTorneo.EN_CURSO) {
            return "El torneo no está en curso: no se pueden registrar resultados.";
        }
        if (partida.getEstado() != EstadoPartida.PROGRAMADA) {
            return "Solo se puede registrar el resultado de una partida programada.";
        }
        return null;
    }

    private void cargarResultado(Model model, Torneo torneo, Partida partida, Map<String, String> valores) {
        model.addAttribute("torneo", torneo);
        model.addAttribute("partida", partida);
        model.addAttribute("porEquipos", torneo.getModalidad() == Modalidad.POR_EQUIPOS);
        model.addAttribute("jugadoresA", jugadoresDe(partida.getInscripcionA()));
        model.addAttribute("jugadoresB", jugadoresDe(partida.getInscripcionB()));
        model.addAttribute("valores", valores);
    }

    /** Individual: el jugador. Por equipos: los miembros activos del equipo. */
    private List<Usuario> jugadoresDe(Inscripcion inscripcion) {
        if (inscripcion.getJugador() != null) {
            return List.of(inscripcion.getJugador());
        }
        Equipo equipo = inscripcion.getEquipo();
        List<Usuario> jugadores = new ArrayList<>();
        for (MiembroEquipo m : miembroRepository.findByEquipoAndActivoTrueOrderByJugadorNombreUsuarioAsc(equipo)) {
            jugadores.add(m.getJugador());
        }
        return jugadores;
    }

    private ParticipacionPartida participacion(Partida partida, Usuario jugador, int puntaje, boolean victoria) {
        ParticipacionPartida pp = new ParticipacionPartida();
        pp.setPartida(partida);
        pp.setJugador(jugador);
        pp.setPuntajeIndividual(puntaje);
        pp.setResultado(victoria ? ResultadoParticipacion.VICTORIA : ResultadoParticipacion.DERROTA);
        return pp;
    }

    /** Convierte a entero >= 0; si falla, agrega el error y devuelve null. */
    private Integer entero(String texto, String campo, List<String> errores) {
        if (texto == null || texto.isBlank()) {
            errores.add(campo + " es obligatorio.");
            return null;
        }
        try {
            int v = Integer.parseInt(texto.trim());
            if (v < 0) {
                errores.add(campo + " no puede ser negativo.");
                return null;
            }
            return v;
        } catch (NumberFormatException e) {
            errores.add(campo + " debe ser un número entero.");
            return null;
        }
    }

    private List<Usuario> concatenar(List<Usuario> a, List<Usuario> b) {
        List<Usuario> todos = new ArrayList<>(a);
        todos.addAll(b);
        return todos;
    }

    private String motivoNoAnulable(Torneo torneo, Partida partida) {
        if (torneo.getEstado() != EstadoTorneo.EN_CURSO) {
            return "El torneo no está en curso: no se pueden anular partidas.";
        }
        if (partida.getEstado() != EstadoPartida.JUGADA) {
            return "Solo se puede anular una partida que ya fue jugada.";
        }
        boolean hayRondaSiguiente = partidaRepository.findByTorneoOrderByRondaAscIdAsc(torneo).stream()
                .anyMatch(p -> p.getRonda() > partida.getRonda());
        if (hayRondaSiguiente) {
            return "La ronda siguiente ya fue generada: no se puede anular esta partida.";
        }
        return null;
    }

    private Map<Integer, List<Partida>> agrupar(List<Partida> partidas) {
        Map<Integer, List<Partida>> rondas = new LinkedHashMap<>();
        for (Partida p : partidas) {
            rondas.computeIfAbsent(p.getRonda(), k -> new ArrayList<>()).add(p);
        }
        return rondas;
    }

    /** Inscripciones que participan en una ronda y no aparecen en ninguna de sus partidas (pase libre). */
    private List<Inscripcion> libresDe(List<Inscripcion> participantes, List<Partida> partidas) {
        Set<Long> enJuego = new HashSet<>();
        for (Partida p : partidas) {
            enJuego.add(p.getInscripcionA().getId());
            enJuego.add(p.getInscripcionB().getId());
        }
        List<Inscripcion> libres = new ArrayList<>();
        for (Inscripcion i : participantes) {
            if (!enJuego.contains(i.getId())) libres.add(i);
        }
        return libres;
    }

    /** Participantes de la ronda siguiente: quien tuvo pase libre más los ganadores (partidas JUGADA). */
    private List<Inscripcion> siguientes(List<Inscripcion> participantes, List<Partida> partidas) {
        List<Inscripcion> resultado = new ArrayList<>(libresDe(participantes, partidas));
        for (Partida p : partidas) {
            if (p.getEstado() == EstadoPartida.JUGADA && p.getGanador() != null) resultado.add(p.getGanador());
        }
        return resultado;
    }

    /** Participantes de una ronda, reconstruidos desde las inscripciones aprobadas. */
    private List<Inscripcion> participantesDeRonda(Torneo torneo, Map<Integer, List<Partida>> rondas, int ronda) {
        List<Inscripcion> participantes =
                new ArrayList<>(inscripcionRepository.findByTorneoAndEstado(torneo, EstadoInscripcion.APROBADA));
        for (int r = 1; r < ronda; r++) {
            participantes = siguientes(participantes, rondas.getOrDefault(r, List.of()));
        }
        return participantes;
    }

    /**
     * SDD-18: cuando la última partida de una ronda queda JUGADA (sin contar las ANULADAS ni
     * sus reemplazos pendientes), crea la ronda siguiente con los ganadores y la inscripción con
     * pase libre. Si solo queda un ganador, no crea más partidas. Devuelve un texto para el mensaje.
     */
    private String avanzarRonda(Torneo torneo, int ronda) {
        Map<Integer, List<Partida>> rondas = agrupar(partidaRepository.findByTorneoOrderByRondaAscIdAsc(torneo));
        List<Partida> actual = rondas.get(ronda);
        if (actual == null || actual.stream().anyMatch(p -> p.getEstado() == EstadoPartida.PROGRAMADA)) {
            return ""; // quedan partidas por jugar en esta ronda
        }
        if (rondas.containsKey(ronda + 1)) {
            return ""; // la ronda siguiente ya existe
        }

        List<Inscripcion> participantes = participantesDeRonda(torneo, rondas, ronda);
        List<Inscripcion> libres = libresDe(participantes, actual);
        List<Inscripcion> siguientes = siguientes(participantes, actual);

        if (siguientes.size() < 2) {
            return " Fue la final: ya puedes cerrar el torneo.";
        }

        // Quien ya tuvo pase libre se empareja primero; el nuevo pase libre (si el total es impar)
        // recae en un ganador, no en quien ya lo tuvo.
        Set<Long> idsLibres = new HashSet<>();
        libres.forEach(i -> idsLibres.add(i.getId()));
        List<Inscripcion> ganadores = new ArrayList<>();
        for (Inscripcion i : siguientes) {
            if (!idsLibres.contains(i.getId())) ganadores.add(i);
        }
        Collections.shuffle(ganadores);
        List<Inscripcion> orden = new ArrayList<>(libres);
        orden.addAll(ganadores);

        int creadas = 0;
        for (int i = 0; i + 1 < orden.size(); i += 2) {
            crearPartida(torneo, ronda + 1, orden.get(i), orden.get(i + 1));
            creadas++;
        }
        return " Ronda " + ronda + " completada: se crearon " + creadas + " partida(s) de la ronda " + (ronda + 1)
                + (orden.size() % 2 != 0 ? ", con 1 pase libre." : ".");
    }

    /** SDD-20: el campeón existe cuando no hay partidas pendientes y solo queda un participante. */
    private Inscripcion campeon(Torneo torneo) {
        List<Partida> todas = partidaRepository.findByTorneoOrderByRondaAscIdAsc(torneo);
        if (todas.isEmpty() || todas.stream().anyMatch(p -> p.getEstado() == EstadoPartida.PROGRAMADA)) {
            return null;
        }
        Map<Integer, List<Partida>> rondas = agrupar(todas);
        int ultima = rondas.keySet().stream().mapToInt(Integer::intValue).max().orElse(0);
        List<Inscripcion> restantes =
                siguientes(participantesDeRonda(torneo, rondas, ultima), rondas.get(ultima));
        return restantes.size() == 1 ? restantes.get(0) : null;
    }

    static String nombre(Inscripcion i) {
        return i.getJugador() != null ? i.getJugador().getNombreUsuario() : i.getEquipo().getNombre();
    }

    /**
     * Inscripciones con pase libre en cada ronda: las que participan en la ronda pero no
     * aparecen en ninguna de sus partidas. Los participantes de la ronda siguiente son los
     * ganadores de la ronda actual más quien tuvo pase libre.
     */
    private Map<Integer, List<Inscripcion>> pasesLibres(Torneo torneo, Map<Integer, List<Partida>> rondas) {
        Map<Integer, List<Inscripcion>> resultado = new LinkedHashMap<>();
        List<Inscripcion> participantes = inscripcionRepository.findByTorneoAndEstado(torneo, EstadoInscripcion.APROBADA);

        for (Map.Entry<Integer, List<Partida>> ronda : rondas.entrySet()) {
            Set<Long> enJuego = new HashSet<>();
            for (Partida p : ronda.getValue()) {
                enJuego.add(p.getInscripcionA().getId());
                enJuego.add(p.getInscripcionB().getId());
            }
            List<Inscripcion> libres = new ArrayList<>();
            for (Inscripcion i : participantes) {
                if (!enJuego.contains(i.getId())) libres.add(i);
            }
            if (!libres.isEmpty()) resultado.put(ronda.getKey(), libres);

            List<Inscripcion> siguiente = new ArrayList<>(libres);
            for (Partida p : ronda.getValue()) {
                if (p.getEstado() == EstadoPartida.JUGADA && p.getGanador() != null) siguiente.add(p.getGanador());
            }
            participantes = siguiente;
        }
        return resultado;
    }
}
