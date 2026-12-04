package com.clutchzone.controller;

import com.clutchzone.dto.EstadisticaJuego;
import com.clutchzone.dto.ParticipacionTorneo;
import com.clutchzone.form.TorneoForm;
import com.clutchzone.model.Equipo;
import com.clutchzone.model.EstadoPartida;
import com.clutchzone.model.EstadoTorneo;
import com.clutchzone.model.Inscripcion;
import com.clutchzone.model.MiembroEquipo;
import com.clutchzone.model.Modalidad;
import com.clutchzone.model.ResultadoParticipacion;
import com.clutchzone.model.Rol;
import com.clutchzone.model.Torneo;
import com.clutchzone.model.Usuario;
import com.clutchzone.repository.EquipoRepository;
import com.clutchzone.repository.InscripcionRepository;
import com.clutchzone.repository.MiembroEquipoRepository;
import com.clutchzone.repository.ParticipacionPartidaRepository;
import com.clutchzone.repository.RolRepository;
import com.clutchzone.repository.TorneoRepository;
import com.clutchzone.repository.UsuarioRepository;
import com.clutchzone.repository.VideojuegoRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.security.Principal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Perfil del usuario registrado (cualquier rol). Reúne sus datos, el cambio de contraseña, la
 * activación opcional del rol Coach (SDD-07) y, debajo, una sección por cada rol que tenga:
 * Jugador (sus torneos, historial y equipos), Coach (sus equipos y creación de equipos),
 * Organizador (sus torneos y creación de torneos) y Administrador (accesos).
 * Sin capa Service: el controlador usa directamente los repositorios JPA.
 */
@Controller
public class PerfilController {

    private static final int TORNEOS_RECIENTES = 5;

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final InscripcionRepository inscripcionRepository;
    private final MiembroEquipoRepository miembroRepository;
    private final EquipoRepository equipoRepository;
    private final TorneoRepository torneoRepository;
    private final ParticipacionPartidaRepository participacionRepository;
    private final VideojuegoRepository videojuegoRepository;

    public PerfilController(UsuarioRepository usuarioRepository,
                            RolRepository rolRepository,
                            InscripcionRepository inscripcionRepository,
                            MiembroEquipoRepository miembroRepository,
                            EquipoRepository equipoRepository,
                            TorneoRepository torneoRepository,
                            ParticipacionPartidaRepository participacionRepository,
                            VideojuegoRepository videojuegoRepository) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.inscripcionRepository = inscripcionRepository;
        this.miembroRepository = miembroRepository;
        this.equipoRepository = equipoRepository;
        this.torneoRepository = torneoRepository;
        this.participacionRepository = participacionRepository;
        this.videojuegoRepository = videojuegoRepository;
    }

    /** Rutas anteriores del panel y del perfil del Jugador: ahora todo vive en /perfil. */
    @GetMapping({"/panel", "/jugador/perfil"})
    public String rutasAnteriores() {
        return "redirect:/perfil";
    }

    @GetMapping("/perfil")
    public String perfil(Principal principal, Model model) {
        Usuario usuario = usuarioRepository.findByNombreUsuario(principal.getName()).orElseThrow();

        model.addAttribute("usuario", usuario);
        model.addAttribute("esCoach", usuario.tieneRol(Rol.COACH));
        model.addAttribute("roles", usuario.getRoles().stream().map(Rol::getNombreRol).sorted().toList());

        // Valores vacíos por defecto: la sección de un rol que no se cargue queda vacía, sin errores
        model.addAttribute("totalPartidas", 0L);
        model.addAttribute("totalVictorias", 0L);
        model.addAttribute("totalPuntos", 0L);
        model.addAttribute("torneosActivos", List.<ParticipacionTorneo>of());
        model.addAttribute("torneosHistorial", List.<ParticipacionTorneo>of());
        model.addAttribute("equiposComoJugador", List.<MiembroEquipo>of());
        model.addAttribute("equiposDirigidos", List.<Equipo>of());
        model.addAttribute("activosEquipo", new HashMap<Long, Long>());
        model.addAttribute("inscripcionesEquipos", List.<Inscripcion>of());
        model.addAttribute("misTorneos", List.<Torneo>of());
        model.addAttribute("torneosPorEstado", new EnumMap<EstadoTorneo, Long>(EstadoTorneo.class));
        model.addAttribute("videojuegos", List.of());
        model.addAttribute("modalidades", Modalidad.values());
        model.addAttribute("torneoForm", new TorneoForm());

        if (usuario.tieneRol(Rol.JUGADOR)) {
            cargarJugador(usuario, model);
        }
        if (usuario.tieneRol(Rol.COACH)) {
            cargarCoach(usuario, model);
        }
        if (usuario.tieneRol(Rol.ORGANIZADOR)) {
            cargarOrganizador(usuario, model);
        }
        return "perfil";
    }

    // ------------------------------------------------------------ activar rol Coach (SDD-07)

    @PostMapping("/jugador/activar-coach")
    public String activarCoach(Principal principal,
                               HttpServletRequest request,
                               HttpServletResponse response,
                               RedirectAttributes flash) {
        Usuario usuario = usuarioRepository.findByNombreUsuario(principal.getName()).orElseThrow();

        if (usuario.tieneRol(Rol.COACH)) {
            flash.addFlashAttribute("info", "Tu cuenta ya tiene el rol Coach.");
            return "redirect:/perfil";
        }

        Rol rolCoach = rolRepository.findByNombreRol(Rol.COACH)
                .orElseThrow(() -> new IllegalStateException(
                        "No existe el rol COACH. Revisa que data.sql se haya ejecutado."));
        usuario.getRoles().add(rolCoach); // conserva JUGADOR y agrega COACH en usuario_rol
        usuarioRepository.save(usuario);

        actualizarSesion(usuario, request, response);

        flash.addFlashAttribute("exito", "Rol Coach activado. Ya puedes crear y administrar equipos.");
        return "redirect:/perfil";
    }

    /**
     * Spring Security carga los roles al iniciar sesión. Para que el menú y los permisos
     * reflejen el rol nuevo sin cerrar sesión, se rehace la autenticación de la sesión actual.
     */
    private void actualizarSesion(Usuario usuario, HttpServletRequest request, HttpServletResponse response) {
        Authentication actual = SecurityContextHolder.getContext().getAuthentication();
        List<GrantedAuthority> autoridades = usuario.getRoles().stream()
                .<GrantedAuthority>map(r -> new SimpleGrantedAuthority("ROLE_" + r.getNombreRol()))
                .toList();
        UsernamePasswordAuthenticationToken nueva = UsernamePasswordAuthenticationToken
                .authenticated(actual.getPrincipal(), actual.getCredentials(), autoridades);
        nueva.setDetails(actual.getDetails());

        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(nueva);
        SecurityContextHolder.setContext(contexto);
        new HttpSessionSecurityContextRepository().saveContext(contexto, request, response);
    }

    // ------------------------------------------------------------ Jugador

    private void cargarJugador(Usuario jugador, Model model) {
        // Resumen de estadísticas (la misma consulta de "Mis estadísticas")
        List<EstadisticaJuego> filas = participacionRepository.estadisticasPorJugador(
                jugador, EstadoPartida.JUGADA, ResultadoParticipacion.VICTORIA);
        model.addAttribute("totalPartidas", filas.stream().mapToLong(EstadisticaJuego::partidas).sum());
        model.addAttribute("totalVictorias", filas.stream().mapToLong(EstadisticaJuego::victorias).sum());
        model.addAttribute("totalPuntos", filas.stream().mapToLong(EstadisticaJuego::puntos).sum());

        // Un mismo torneo aparece una sola vez, con la forma de participación más concreta
        Map<Long, ParticipacionTorneo> porTorneo = new LinkedHashMap<>();
        for (Inscripcion i : inscripcionRepository.findByJugador(jugador)) {
            porTorneo.put(i.getTorneo().getId(), new ParticipacionTorneo(i.getTorneo(), "Individual", i.getEstado()));
        }
        for (Inscripcion i : inscripcionRepository.inscripcionesDeEquiposDelJugador(jugador)) {
            porTorneo.putIfAbsent(i.getTorneo().getId(),
                    new ParticipacionTorneo(i.getTorneo(), "Con el equipo " + i.getEquipo().getNombre(), i.getEstado()));
        }
        // Torneos donde jugó partidas aunque ya no esté en ese equipo
        for (Torneo t : participacionRepository.torneosJugados(jugador)) {
            porTorneo.putIfAbsent(t.getId(), new ParticipacionTorneo(t, "Jugaste en este torneo", null));
        }

        List<ParticipacionTorneo> activos = new ArrayList<>();
        List<ParticipacionTorneo> historial = new ArrayList<>();
        for (ParticipacionTorneo p : porTorneo.values()) {
            (p.torneo().getEstado() == EstadoTorneo.FINALIZADO ? historial : activos).add(p);
        }
        activos.sort(Comparator.comparing((ParticipacionTorneo p) -> p.torneo().getFechaInicio()));
        historial.sort(Comparator.comparing((ParticipacionTorneo p) -> p.torneo().getFechaFin()).reversed());

        model.addAttribute("torneosActivos", activos);
        model.addAttribute("torneosHistorial", historial);
        model.addAttribute("equiposComoJugador",
                miembroRepository.findByJugadorAndActivoTrueOrderByEquipoNombreAsc(jugador));
    }

    // ------------------------------------------------------------ Coach

    private void cargarCoach(Usuario coach, Model model) {
        List<Equipo> equipos = equipoRepository.findByCoachOrderByNombreAsc(coach);
        Map<Long, Long> activos = new HashMap<>();
        for (Equipo e : equipos) {
            activos.put(e.getId(), miembroRepository.countByEquipoAndActivoTrue(e));
        }
        List<Inscripcion> inscripciones = equipos.isEmpty()
                ? List.of()
                : inscripcionRepository.findByEquipoIn(equipos).stream()
                        .sorted(Comparator.comparing(Inscripcion::getFechaRegistro).reversed())
                        .toList();

        model.addAttribute("equiposDirigidos", equipos);
        model.addAttribute("activosEquipo", activos);
        model.addAttribute("inscripcionesEquipos", inscripciones);
        model.addAttribute("videojuegos", videojuegoRepository.findByActivoTrueOrderByNombreAsc());
    }

    // ------------------------------------------------------------ Organizador

    private void cargarOrganizador(Usuario organizador, Model model) {
        List<Torneo> torneos = torneoRepository.findByOrganizadorOrderByFechaInicioDesc(organizador);

        Map<EstadoTorneo, Long> porEstado = new EnumMap<>(EstadoTorneo.class);
        for (EstadoTorneo e : EstadoTorneo.values()) {
            porEstado.put(e, 0L);
        }
        for (Torneo t : torneos) {
            porEstado.merge(t.getEstado(), 1L, Long::sum);
        }

        model.addAttribute("misTorneos", torneos.stream().limit(TORNEOS_RECIENTES).toList());
        model.addAttribute("totalMisTorneos", torneos.size());
        model.addAttribute("torneosPorEstado", porEstado);
        model.addAttribute("videojuegos", videojuegoRepository.findByActivoTrueOrderByNombreAsc());
    }
}
