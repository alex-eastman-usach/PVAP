package com.example.demo.service;

/**
 * Valida un RUT chileno con el algoritmo módulo 11.
 * Acepta el RUT con o sin puntos, siempre con guion antes del dígito verificador.
 */
public final class ValidadorRut {

    private ValidadorRut() {
    }

    public static boolean esValido(String rut) {
        if (rut == null) {
            return false;
        }
        if (!rut.trim().matches("(?:[0-9]{1,9}|[0-9]{1,3}(?:[.][0-9]{3}){1,2})-[0-9Kk]")) {
            return false;
        }
        String limpio = rut.trim().replace(".", "").toUpperCase();
        String cuerpo = limpio.substring(0, limpio.length() - 2);
        char digitoIngresado = limpio.charAt(limpio.length() - 1);
        return digitoIngresado == calcularDigito(cuerpo);
    }

    static char calcularDigito(String cuerpo) {
        int suma = 0;
        int factor = 2;
        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += (cuerpo.charAt(i) - '0') * factor;
            factor = (factor == 7) ? 2 : factor + 1;
        }
        int resto = 11 - (suma % 11);
        if (resto == 11) {
            return '0';
        }
        if (resto == 10) {
            return 'K';
        }
        return (char) ('0' + resto);
    }
}