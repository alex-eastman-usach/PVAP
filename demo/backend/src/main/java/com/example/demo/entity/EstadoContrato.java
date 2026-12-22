package com.example.demo.entity;

public enum EstadoContrato {
    PENDIENTE_RECOLECCION,
    PROGRAMADO,
    EN_PROCESO,
    COMPLETADO,
    CANCELADO;

    public boolean puedeProgramar() {
        return this == PENDIENTE_RECOLECCION || this == PROGRAMADO;
    }

    public boolean puedeIniciar() {
        return this == PROGRAMADO;
    }

    public boolean puedeCerrar() {
        return this == EN_PROCESO;
    }

    public boolean puedeCancelar() {
        return this != COMPLETADO && this != CANCELADO;
    }
}
