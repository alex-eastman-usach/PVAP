package com.example.demo.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

public final class CalculoTarifa {
    private CalculoTarifa() {}

    public record Montos(BigDecimal neto, BigDecimal iva, BigDecimal total) {}

    public static Montos calcular(BigDecimal tarifa, String unidad, BigDecimal kilos) {
        if (tarifa == null || tarifa.signum() < 0 || kilos == null || kilos.signum() <= 0 || unidad == null) {
            throw new IllegalArgumentException("Tarifa o peso inválidos");
        }
        BigDecimal neto = switch (unidad.toLowerCase(Locale.ROOT)) {
            case "kg" -> tarifa.multiply(kilos);
            case "retiro" -> tarifa;
            default -> throw new IllegalArgumentException("Tarifa no configurada");
        };
        neto = neto.setScale(0, RoundingMode.HALF_UP);
        BigDecimal iva = neto.multiply(new BigDecimal("0.19")).setScale(0, RoundingMode.HALF_UP);
        BigDecimal total = neto.add(iva);
        if (total.compareTo(new BigDecimal("9999999999")) > 0) {
            throw new IllegalArgumentException("Monto fuera del rango permitido");
        }
        return new Montos(neto, iva, total);
    }
}
