package com.example.demo.service;

public enum SimuladorSii {
    ACEPTAR, REJECT_ONCE, TIMEOUT_ONCE;

    public record Recepcion(String estado, String detalle) {}

    public Recepcion recibir(int intento) {
        if (intento < 1) throw new IllegalArgumentException("Intento inválido");
        if (intento == 1 && this == REJECT_ONCE) {
            return new Recepcion("RECHAZADO", "Rechazo simulado por indisponibilidad temporal del receptor. Reintenta con el mismo folio.");
        }
        if (intento == 1 && this == TIMEOUT_ONCE) {
            return new Recepcion("PENDIENTE", "El simulador no respondió a tiempo. Puedes reintentar la recepción con el mismo folio.");
        }
        return new Recepcion("ACEPTADO", "Recepción simulada aceptada.");
    }
}
