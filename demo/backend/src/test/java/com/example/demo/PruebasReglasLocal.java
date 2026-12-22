package com.example.demo;

import com.example.demo.entity.EstadoContrato;
import com.example.demo.service.CalculoTarifa;
import com.example.demo.service.SimuladorSii;
import java.math.BigDecimal;

/** Pruebas ejecutables con JDK, incluso sin resolver dependencias de Gradle. */
public class PruebasReglasLocal {
    public static void main(String[] args) {
        verificar(CalculoTarifa.calcular(new BigDecimal("120"), "kg", new BigDecimal("12.5")),
                "1500", "285", "1785");
        verificar(CalculoTarifa.calcular(new BigDecimal("9000"), "retiro", new BigDecimal("40")),
                "9000", "1710", "10710");
        verificar(CalculoTarifa.calcular(new BigDecimal("100.50"), "kg", BigDecimal.ONE),
                "101", "19", "120");
        invalido(() -> CalculoTarifa.calcular(BigDecimal.ONE, "kg", BigDecimal.ZERO));
        invalido(() -> CalculoTarifa.calcular(BigDecimal.ONE, "otra", BigDecimal.ONE));
        invalido(() -> CalculoTarifa.calcular(new BigDecimal("9999999999"), "kg", BigDecimal.TEN));
        exigir(EstadoContrato.PENDIENTE_RECOLECCION.puedeProgramar(), "Pendiente programable");
        exigir(EstadoContrato.PROGRAMADO.puedeProgramar(), "Reprogramable");
        exigir(EstadoContrato.PROGRAMADO.puedeIniciar(), "Programado inicia");
        exigir(!EstadoContrato.PENDIENTE_RECOLECCION.puedeIniciar(), "Inicio sin programación");
        exigir(EstadoContrato.EN_PROCESO.puedeCerrar(), "En proceso cierra");
        for (EstadoContrato estado : EstadoContrato.values()) {
            boolean terminal = estado == EstadoContrato.COMPLETADO || estado == EstadoContrato.CANCELADO;
            exigir(estado.puedeCancelar() == !terminal, "Cancelación según estado " + estado);
            if (terminal) {
                exigir(!estado.puedeCerrar() && !estado.puedeProgramar() && !estado.puedeIniciar(), "Estado terminal");
            }
        }
        exigir(SimuladorSii.ACEPTAR.recibir(1).estado().equals("ACEPTADO"), "Aceptación normal");
        exigir(SimuladorSii.REJECT_ONCE.recibir(1).estado().equals("RECHAZADO"), "Rechazo");
        exigir(SimuladorSii.TIMEOUT_ONCE.recibir(1).estado().equals("PENDIENTE"), "Timeout");
        exigir(SimuladorSii.REJECT_ONCE.recibir(2).estado().equals("ACEPTADO"), "Reintento rechazo");
        exigir(SimuladorSii.TIMEOUT_ONCE.recibir(2).estado().equals("ACEPTADO"), "Reintento timeout");
        System.out.println("Reglas de tarifa, transiciones y simulador SII: todas las comprobaciones pasan.");
    }

    private static void verificar(CalculoTarifa.Montos actual, String neto, String iva, String total) {
        exigir(actual.neto().compareTo(new BigDecimal(neto)) == 0, "Neto");
        exigir(actual.iva().compareTo(new BigDecimal(iva)) == 0, "IVA");
        exigir(actual.total().compareTo(new BigDecimal(total)) == 0, "Total");
    }

    private static void invalido(Runnable calculo) {
        try {
            calculo.run();
        } catch (IllegalArgumentException ex) {
            return;
        }
        throw new AssertionError("Se esperaba rechazo del cálculo");
    }

    private static void exigir(boolean condicion, String mensaje) {
        if (!condicion) throw new AssertionError(mensaje);
    }
}
