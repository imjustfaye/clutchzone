package com.clutchzone.dto;

/**
 * Fila de estadísticas de un jugador en un videojuego (SDD-25).
 * No es una entidad: la construye directamente la consulta JPQL (constructor expression).
 * Las estadísticas no se guardan: se calculan en cada consulta con los resultados vigentes.
 */
public record EstadisticaJuego(String videojuego, Long partidas, Long victorias, Long puntos) {

    public long derrotas() {
        return partidas - victorias;
    }

    /** Porcentaje de victorias, de 0 a 100. */
    public double porcentajeVictorias() {
        return partidas == 0 ? 0 : victorias * 100.0 / partidas;
    }
}
