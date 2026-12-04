package com.clutchzone.model;

public enum EstadoTorneo {
    BORRADOR("Borrador"),
    INSCRIPCIONES("Inscripciones abiertas"),
    EN_CURSO("En curso"),
    FINALIZADO("Finalizado");

    private final String etiqueta;

    EstadoTorneo(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
