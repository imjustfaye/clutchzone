package com.clutchzone.controller;

import com.clutchzone.dto.EstadisticaJugador;
import com.clutchzone.model.EstadoPartida;
import com.clutchzone.model.EstadoTorneo;
import com.clutchzone.model.ResultadoParticipacion;
import com.clutchzone.model.Rol;
import com.clutchzone.repository.ParticipacionPartidaRepository;
import com.clutchzone.repository.PartidaRepository;
import com.clutchzone.repository.RolRepository;
import com.clutchzone.repository.TorneoRepository;
import com.clutchzone.repository.UsuarioRepository;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Panel de métricas globales del Administrador (SDD-29). La ruta /admin/** solo admite el rol
 * ADMINISTRADOR (ver SecurityConfig); otro rol recibe 403.
 * Todas las cifras salen de consultas JPQL. Sin capa Service: usa directamente los repositorios.
 */
@Controller
public class AdminPanelController {

    private static final int TOP_JUGADORES = 5;

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final TorneoRepository torneoRepository;
    private final PartidaRepository partidaRepository;
    private final ParticipacionPartidaRepository participacionRepository;

    public AdminPanelController(UsuarioRepository usuarioRepository,
                                RolRepository rolRepository,
                                TorneoRepository torneoRepository,
                                PartidaRepository partidaRepository,
                                ParticipacionPartidaRepository participacionRepository) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.torneoRepository = torneoRepository;
        this.partidaRepository = partidaRepository;
        this.participacionRepository = participacionRepository;
    }

    @GetMapping("/admin/panel")
    public String panel(Model model) {
        // Usuarios por rol: se inicializan todos los roles en 0 para que ninguno falte en el panel
        Map<String, Long> usuariosPorRol = new LinkedHashMap<>();
        rolRepository.findAll(Sort.by("id")).forEach(r -> usuariosPorRol.put(r.getNombreRol(), 0L));
        for (Object[] fila : usuarioRepository.contarPorRol()) {
            usuariosPorRol.put((String) fila[0], (Long) fila[1]);
        }

        // Torneos por estado: también se muestran los estados sin torneos
        Map<EstadoTorneo, Long> torneosPorEstado = new EnumMap<>(EstadoTorneo.class);
        for (EstadoTorneo e : EstadoTorneo.values()) {
            torneosPorEstado.put(e, 0L);
        }
        for (Object[] fila : torneoRepository.contarPorEstado()) {
            torneosPorEstado.put((EstadoTorneo) fila[0], (Long) fila[1]);
        }

        long partidasJugadas = partidaRepository.contarPorEstado(EstadoPartida.JUGADA);

        List<EstadisticaJugador> topJugadores = participacionRepository.jugadoresConMasPartidas(
                EstadoPartida.JUGADA, ResultadoParticipacion.VICTORIA, PageRequest.of(0, TOP_JUGADORES));

        model.addAttribute("usuariosPorRol", usuariosPorRol);
        model.addAttribute("totalUsuarios", usuarioRepository.count());
        model.addAttribute("torneosPorEstado", torneosPorEstado);
        model.addAttribute("partidasJugadas", partidasJugadas);
        model.addAttribute("topJugadores", topJugadores);
        return "admin/panel";
    }
}
