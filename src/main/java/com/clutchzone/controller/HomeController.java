package com.clutchzone.controller;

import com.clutchzone.dto.EstadisticaJugador;
import com.clutchzone.dto.LobbyJuego;
import com.clutchzone.model.EstadoInscripcion;
import com.clutchzone.model.EstadoPartida;
import com.clutchzone.model.EstadoTorneo;
import com.clutchzone.model.ResultadoParticipacion;
import com.clutchzone.model.Rol;
import com.clutchzone.model.Torneo;
import com.clutchzone.model.Videojuego;
import com.clutchzone.repository.InscripcionRepository;
import com.clutchzone.repository.ParticipacionPartidaRepository;
import com.clutchzone.repository.PartidaRepository;
import com.clutchzone.repository.TorneoRepository;
import com.clutchzone.repository.UsuarioRepository;
import com.clutchzone.repository.VideojuegoRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Páginas de entrada. Quien no tiene sesión ve la landing en "/"; quien ya ingresó es llevado al
 * lobby, que es también una página pública (no muestra datos personales).
 * Los datos salen de la base de datos (JPA), no son cifras escritas a mano.
 * Sin capa Service: el controlador usa directamente los repositorios.
 */
@Controller
public class HomeController {

    private static final int TORNEOS_EN_LANDING = 3;
    private static final int TORNEOS_POR_JUEGO = 6;
    private static final int TOP_POR_JUEGO = 5;

    private final TorneoRepository torneoRepository;
    private final UsuarioRepository usuarioRepository;
    private final PartidaRepository partidaRepository;
    private final VideojuegoRepository videojuegoRepository;
    private final InscripcionRepository inscripcionRepository;
    private final ParticipacionPartidaRepository participacionRepository;

    public HomeController(TorneoRepository torneoRepository,
                          UsuarioRepository usuarioRepository,
                          PartidaRepository partidaRepository,
                          VideojuegoRepository videojuegoRepository,
                          InscripcionRepository inscripcionRepository,
                          ParticipacionPartidaRepository participacionRepository) {
        this.torneoRepository = torneoRepository;
        this.usuarioRepository = usuarioRepository;
        this.partidaRepository = partidaRepository;
        this.videojuegoRepository = videojuegoRepository;
        this.inscripcionRepository = inscripcionRepository;
        this.participacionRepository = participacionRepository;
    }

    @GetMapping("/")
    public String inicio(Authentication autenticacion, Model model) {
        boolean conSesion = autenticacion != null
                && autenticacion.isAuthenticated()
                && !(autenticacion instanceof AnonymousAuthenticationToken);
        if (conSesion) {
            return "redirect:/lobby"; // el logo lleva aquí: con sesión, al lobby
        }
        return landing(model);
    }

    @GetMapping("/bienvenida")
    public String bienvenida(Model model) {
        return landing(model);
    }

    // ------------------------------------------------------------ landing

    private String landing(Model model) {
        List<Torneo> abiertos = torneoRepository.findByEstadoOrderByFechaInicioAsc(EstadoTorneo.INSCRIPCIONES);

        long jugadores = 0;
        for (Object[] fila : usuarioRepository.contarPorRol()) {
            if (Rol.JUGADOR.equals(fila[0])) {
                jugadores = (Long) fila[1];
            }
        }

        Torneo destacado = agregarDestacado(model, abiertos);

        // El resto de torneos abiertos (sin repetir el destacado)
        List<Torneo> otros = abiertos.stream().filter(t -> !t.equals(destacado)).limit(TORNEOS_EN_LANDING).toList();

        model.addAttribute("totalTorneosAbiertos", abiertos.size());
        model.addAttribute("torneosAbiertos", otros);
        model.addAttribute("totalJugadores", jugadores);
        model.addAttribute("partidasJugadas", partidaRepository.contarPorEstado(EstadoPartida.JUGADA));
        model.addAttribute("videojuegos", videojuegoRepository.findByActivoTrueOrderByNombreAsc());
        return "landing";
    }

    // ------------------------------------------------------------ lobby

    @GetMapping("/lobby")
    public String lobby(Model model) {
        agregarDestacado(model, torneoRepository.findByEstadoOrderByFechaInicioAsc(EstadoTorneo.INSCRIPCIONES));

        // Una sola consulta con todos los torneos públicos, agrupados por videojuego
        Map<Long, List<Torneo>> porJuego = torneoRepository
                .findByEstadoNotOrderByFechaInicioDesc(EstadoTorneo.BORRADOR).stream()
                .collect(Collectors.groupingBy(t -> t.getVideojuego().getId()));

        List<LobbyJuego> pestanas = new ArrayList<>();
        for (Videojuego juego : videojuegoRepository.findByActivoTrueOrderByNombreAsc()) {
            List<EstadisticaJugador> ranking = participacionRepository.rankingPorVideojuego(
                    juego, EstadoPartida.JUGADA, ResultadoParticipacion.VICTORIA,
                    PageRequest.of(0, TOP_POR_JUEGO));
            pestanas.add(new LobbyJuego(juego, ordenarParaLobby(porJuego.getOrDefault(juego.getId(), List.of())), ranking));
        }
        model.addAttribute("juegosLobby", pestanas);
        return "lobby";
    }

    /** Primero los que aceptan inscripciones, luego los que se están jugando y por último los terminados. */
    private List<Torneo> ordenarParaLobby(List<Torneo> torneos) {
        List<Torneo> orden = new ArrayList<>();
        torneos.stream().filter(t -> t.getEstado() == EstadoTorneo.INSCRIPCIONES)
                .sorted(Comparator.comparing(Torneo::getFechaInicio)).forEach(orden::add);
        torneos.stream().filter(t -> t.getEstado() == EstadoTorneo.EN_CURSO)
                .sorted(Comparator.comparing(Torneo::getFechaInicio)).forEach(orden::add);
        torneos.stream().filter(t -> t.getEstado() == EstadoTorneo.FINALIZADO)
                .sorted(Comparator.comparing(Torneo::getFechaFin).reversed()).forEach(orden::add);
        return orden.stream().limit(TORNEOS_POR_JUEGO).toList();
    }

    // ------------------------------------------------------------ torneo destacado (landing y lobby)

    /**
     * Torneo destacado: entre los abiertos (ya ordenados por fecha de inicio), el primero que tenga
     * premio; si ninguno lo tiene, el que empiece primero. Agrega al modelo sus cupos reales.
     */
    private Torneo agregarDestacado(Model model, List<Torneo> abiertos) {
        Optional<Torneo> elegido = abiertos.stream().filter(t -> t.getPremio() != null).findFirst();
        if (elegido.isEmpty() && !abiertos.isEmpty()) {
            elegido = Optional.of(abiertos.get(0));
        }
        Torneo destacado = elegido.orElse(null);
        if (destacado != null) {
            long aprobados = inscripcionRepository.countByTorneoAndEstado(destacado, EstadoInscripcion.APROBADA);
            model.addAttribute("cuposAprobados", aprobados);
            model.addAttribute("cuposLibres", Math.max(0, destacado.getCuposMaximos() - aprobados));
            model.addAttribute("porcentajeCupos",
                    Math.min(100, Math.round(aprobados * 100.0 / destacado.getCuposMaximos())));
        }
        model.addAttribute("destacado", destacado);
        return destacado;
    }
}
