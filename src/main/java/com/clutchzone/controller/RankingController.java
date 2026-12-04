package com.clutchzone.controller;

import com.clutchzone.dto.EstadisticaJugador;
import com.clutchzone.model.EstadoPartida;
import com.clutchzone.model.ResultadoParticipacion;
import com.clutchzone.model.Videojuego;
import com.clutchzone.repository.ParticipacionPartidaRepository;
import com.clutchzone.repository.VideojuegoRepository;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Ranking público por videojuego (SDD-27): cualquier persona, sin cuenta, ve los 10 mejores
 * jugadores por victorias (puntos como desempate), calculados con JPQL sobre partidas JUGADA.
 * Sin capa Service: el controlador usa directamente los repositorios JPA.
 */
@Controller
public class RankingController {

    private static final int TAMANO_RANKING = 10;

    private final VideojuegoRepository videojuegoRepository;
    private final ParticipacionPartidaRepository participacionRepository;

    public RankingController(VideojuegoRepository videojuegoRepository,
                             ParticipacionPartidaRepository participacionRepository) {
        this.videojuegoRepository = videojuegoRepository;
        this.participacionRepository = participacionRepository;
    }

    @GetMapping("/ranking")
    public String ranking(@RequestParam(name = "juego", required = false) Long juegoId, Model model) {
        // Se listan todos los juegos (también los desactivados): su historial sigue siendo consultable
        List<Videojuego> juegos = videojuegoRepository.findAll(Sort.by("nombre"));
        model.addAttribute("videojuegos", juegos);

        Videojuego seleccionado = null;
        if (juegoId != null) {
            seleccionado = videojuegoRepository.findById(juegoId).orElse(null);
        } else if (!juegos.isEmpty()) {
            seleccionado = juegos.get(0);
        }
        model.addAttribute("seleccionado", seleccionado);

        List<EstadisticaJugador> ranking = List.of();
        if (seleccionado != null) {
            ranking = participacionRepository.rankingPorVideojuego(
                    seleccionado, EstadoPartida.JUGADA, ResultadoParticipacion.VICTORIA,
                    PageRequest.of(0, TAMANO_RANKING));
        }
        model.addAttribute("ranking", ranking);
        model.addAttribute("juegoNoEncontrado", juegoId != null && seleccionado == null);
        return "ranking";
    }
}
