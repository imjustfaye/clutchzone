package com.clutchzone.dto;

import com.clutchzone.model.Torneo;
import com.clutchzone.model.Videojuego;
import java.util.List;

/** Una pestaña del lobby: un videojuego con sus torneos visibles y su Top de jugadores. */
public record LobbyJuego(Videojuego juego, List<Torneo> torneos, List<EstadisticaJugador> ranking) {
}
