package com.clutchzone.model;

public enum Modalidad {
    INDIVIDUAL("Individual"),
    POR_EQUIPOS("Por equipos");

    private final String etiqueta;

    Modalidad(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
