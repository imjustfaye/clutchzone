package com.clutchzone.dto;

/**
 * Estadísticas de un jugador dentro de un videojuego (SDD-26, y base del ranking de SDD-27).
 * La construye directamente la consulta JPQL (constructor expression); no es una entidad.
 */
public record EstadisticaJugador(Long idJugador, String nombreUsuario,
                                 Long partidas, Long victorias, Long puntos) {

    public long derrotas() {
        return partidas - victorias;
    }

    /** Porcentaje de victorias, de 0 a 100. */
    public double porcentajeVictorias() {
        return partidas == 0 ? 0 : victorias * 100.0 / partidas;
    }
}
