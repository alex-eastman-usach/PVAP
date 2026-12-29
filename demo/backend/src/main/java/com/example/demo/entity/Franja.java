package com.example.demo.entity;

import java.time.LocalTime;
import java.util.Optional;

public enum Franja {
    MANANA("Mañana", 9, 13),
    TARDE("Tarde", 14, 18);

    public final String nombre;
    public final LocalTime inicio;
    public final LocalTime fin;

    Franja(String nombre, int inicio, int fin) {
        this.nombre = nombre;
        this.inicio = LocalTime.of(inicio, 0);
        this.fin = LocalTime.of(fin, 0);
    }

    public String etiqueta() {
        return nombre + " (" + inicio + "–" + fin + ")";
    }

    // Aceptar también los formatos que ya guardaban el formulario y los datos de prueba.
    public static Optional<Franja> reconocer(String texto) {
        if (texto == null) return Optional.empty();
        String valor = texto.strip().replace('–', '-').replace(" ", "");
        for (Franja franja : values()) {
            String horas = franja.inicio + "-" + franja.fin;
            if (valor.equalsIgnoreCase(franja.nombre) || valor.equals(horas)
                    || valor.equalsIgnoreCase(franja.nombre + "(" + horas + ")")) {
                return Optional.of(franja);
            }
        }
        return Optional.empty();
    }
}
