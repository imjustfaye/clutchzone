package com.clutchzone.model;

public enum ResultadoParticipacion {
    VICTORIA("Victoria"),
    DERROTA("Derrota");

    private final String etiqueta;

    ResultadoParticipacion(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
