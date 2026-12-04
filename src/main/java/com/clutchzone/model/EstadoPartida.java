package com.clutchzone.model;

public enum EstadoPartida {
    PROGRAMADA("Programada"),
    JUGADA("Jugada"),
    ANULADA("Anulada");

    private final String etiqueta;

    EstadoPartida(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
