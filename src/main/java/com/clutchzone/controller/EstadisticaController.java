package com.clutchzone.controller;

import com.clutchzone.dto.EstadisticaJuego;
import com.clutchzone.model.EstadoPartida;
import com.clutchzone.model.ResultadoParticipacion;
import com.clutchzone.model.Usuario;
import com.clutchzone.repository.ParticipacionPartidaRepository;
import com.clutchzone.repository.UsuarioRepository;
import java.security.Principal;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Estadísticas del Jugador (SDD-25). Ruta protegida para el rol JUGADOR (/jugador/**).
 * Sin capa Service: el controlador usa directamente el repositorio JPA.
 */
@Controller
public class EstadisticaController {

    private final ParticipacionPartidaRepository participacionRepository;
    private final UsuarioRepository usuarioRepository;

    public EstadisticaController(ParticipacionPartidaRepository participacionRepository,
                                 UsuarioRepository usuarioRepository) {
        this.participacionRepository = participacionRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping("/jugador/estadisticas")
    public String estadisticas(Principal principal, Model model) {
        Usuario jugador = usuarioRepository.findByNombreUsuario(principal.getName()).orElseThrow();
        List<EstadisticaJuego> filas = participacionRepository.estadisticasPorJugador(
                jugador, EstadoPartida.JUGADA, ResultadoParticipacion.VICTORIA);

        model.addAttribute("estadisticas", filas);
        model.addAttribute("totalPartidas", filas.stream().mapToLong(EstadisticaJuego::partidas).sum());
        model.addAttribute("totalVictorias", filas.stream().mapToLong(EstadisticaJuego::victorias).sum());
        model.addAttribute("totalPuntos", filas.stream().mapToLong(EstadisticaJuego::puntos).sum());
        return "jugador/estadisticas";
    }
}
