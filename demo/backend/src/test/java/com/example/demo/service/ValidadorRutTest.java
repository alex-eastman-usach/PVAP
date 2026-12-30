package com.example.demo.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ValidadorRutTest {

    @ParameterizedTest
    @ValueSource(strings = {"11.111.111-1", "76.123.456-0", "12.345.678-5", "12345678-5",
            "00.000.000-0", "10.000.013-K", "10.000.013-k"})
    void aceptaRutConDigitoVerificadorCorrecto(String rut) {
        assertTrue(ValidadorRut.esValido(rut));
    }

    @ParameterizedTest
    @ValueSource(strings = {"11.111.111-5", "76.123.456-7", "76.987.654-3", "12345", "abc-1", "", "11..111111-1", "1.1111111-1"})
    void rechazaRutConDigitoIncorrectoOFormatoInvalido(String rut) {
        assertFalse(ValidadorRut.esValido(rut));
    }

    @Test
    void rechazaRutNulo() {
        assertFalse(ValidadorRut.esValido(null));
    }
}