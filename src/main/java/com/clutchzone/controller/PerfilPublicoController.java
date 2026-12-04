package com.clutchzone.controller;

import com.clutchzone.dto.EstadisticaJuego;
import com.clutchzone.model.EstadoPartida;
import com.clutchzone.model.ResultadoParticipacion;
import com.clutchzone.model.Rol;
import com.clutchzone.model.Usuario;
import com.clutchzone.repository.ParticipacionPartidaRepository;
import com.clutchzone.repository.UsuarioRepository;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

/**
 * Búsqueda y perfil público de jugadores (SDD-28). Rutas públicas, sin cuenta.
 * Por la Ley 1581 de 2012 solo se expone el nombre de usuario y las estadísticas:
 * nunca el correo ni el nombre completo. A las vistas no se les pasa la entidad Usuario.
 * Sin capa Service: el controlador usa directamente los repositorios JPA.
 */
@Controller
public class PerfilPublicoController {

    private static final int MAX_RESULTADOS = 20;
    private static final int MAX_TEXTO = 50;

    private final UsuarioRepository usuarioRepository;
    private final ParticipacionPartidaRepository participacionRepository;

    public PerfilPublicoController(UsuarioRepository usuarioRepository,
                                   ParticipacionPartidaRepository participacionRepository) {
        this.usuarioRepository = usuarioRepository;
        this.participacionRepository = participacionRepository;
    }

    @GetMapping("/jugadores")
    public String buscar(@RequestParam(name = "q", required = false) String q, Model model) {
        String texto = q == null ? "" : q.trim();
        if (texto.length() > MAX_TEXTO) {
            texto = texto.substring(0, MAX_TEXTO);
        }
        model.addAttribute("q", texto);
        model.addAttribute("buscado", !texto.isEmpty());

        List<String> nombres = List.of();
        if (!texto.isEmpty()) {
            nombres = usuarioRepository
                    .buscarPorNombreUsuario(escaparLike(texto), Rol.JUGADOR, PageRequest.of(0, MAX_RESULTADOS))
                    .stream()
                    .map(Usuario::getNombreUsuario) // solo el nombre de usuario llega a la vista
                    .toList();
        }
        model.addAttribute("resultados", nombres);
        return "jugadores/buscar";
    }

    // El usuario va como parámetro de consulta (no en la ruta) para que cualquier carácter
    // del nombre se codifique sin romper la URL.
    @GetMapping("/jugadores/perfil")
    public String perfil(@RequestParam("usuario") String nombreUsuario, Model model) {
        Usuario jugador = usuarioRepository.findByNombreUsuario(nombreUsuario)
                .filter(Usuario::isActivo)
                .filter(u -> u.tieneRol(Rol.JUGADOR))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        List<EstadisticaJuego> filas = participacionRepository.estadisticasPorJugador(
                jugador, EstadoPartida.JUGADA, ResultadoParticipacion.VICTORIA);

        model.addAttribute("nombreUsuario", jugador.getNombreUsuario());
        model.addAttribute("estadisticas", filas);
        model.addAttribute("totalPartidas", filas.stream().mapToLong(EstadisticaJuego::partidas).sum());
        model.addAttribute("totalVictorias", filas.stream().mapToLong(EstadisticaJuego::victorias).sum());
        model.addAttribute("totalPuntos", filas.stream().mapToLong(EstadisticaJuego::puntos).sum());
        return "jugadores/perfil";
    }

    /** Escapa los comodines de LIKE (%, _) y el propio carácter de escape (!), para buscar texto literal. */
    private String escaparLike(String texto) {
        return texto.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }
}
