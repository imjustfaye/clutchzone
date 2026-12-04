package com.clutchzone.dto;

import com.clutchzone.model.EstadoInscripcion;
import com.clutchzone.model.Torneo;

/**
 * Una fila de "Mis torneos" del panel: el torneo, de qué forma participa el jugador
 * ("Individual", "Con el equipo X", "Jugaste en este torneo") y el estado de su inscripción,
 * que es nulo cuando solo se conoce por haber jugado partidas.
 */
public record ParticipacionTorneo(Torneo torneo, String como, EstadoInscripcion estado) {
}
