package com.example.demo.service;

import com.example.demo.dto.ApiDtos.*;
import com.example.demo.config.LimitesCarga;
import java.math.BigDecimal;
import com.example.demo.entity.*;
import com.example.demo.repository.ContratoServicioRepository;
import com.example.demo.repository.ContratoServicioRepository.Ocupacion;
import com.example.demo.repository.CupoFranjaRepository;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
public class AgendaService {
    private final CupoFranjaRepository cupos;
    private final ContratoServicioRepository contratos;
    private final Clock reloj;
    private final int horas;
    private final LimitesCarga carga;

    public AgendaService(CupoFranjaRepository cupos, ContratoServicioRepository contratos, Clock reloj, LimitesCarga carga,
                         @Value("${pvap.agenda.anticipacion-horas}") int horas) {
        if (horas < 0) throw new IllegalArgumentException("La anticipación no puede ser negativa");
        this.cupos = cupos;
        this.contratos = contratos;
        this.reloj = reloj;
        this.horas = horas;
        this.carga = carga;
    }

    @Transactional(readOnly = true)
    public Disponibilidad consultar(LocalDate desde) {
        ZonedDateTime ahora = ZonedDateTime.now(reloj);
        LocalDate inicio = desde == null ? ahora.toLocalDate() : desde;
        List<Ocupacion> registros = contratos.ocupacion(inicio, inicio.plusDays(6));
        List<Turno> turnos = new ArrayList<>();
        Map<Franja, Integer> limites = new EnumMap<>(Franja.class);
        cupos.findAll().forEach(c -> limites.put(c.getFranja(), c.getCapacidad()));
        for (int dia = 0; dia < 7; dia++) {
            LocalDate fecha = inicio.plusDays(dia);
            for (Franja franja : Franja.values()) {
                int capacidad = limites.getOrDefault(franja, 0);
                turnos.add(turno(registros, fecha, franja, capacidad, ahora));
            }
        }
        return new Disponibilidad(ahora.toLocalDate(), horas, turnos);
    }

    // El bloqueo se mantiene hasta que la transacción de alta o traslado confirme el contrato.
    @Transactional(propagation = Propagation.MANDATORY)
    public String reservar(LocalDate fecha, String texto, LocalDate reservaActual, BigDecimal kilos) {
        Franja franja = Franja.reconocer(texto)
                .orElseThrow(() -> ApiException.invalido("Selecciona la franja de mañana o tarde"));
        CupoFranja cupo = cupos.findByFranja(franja)
                .orElseThrow(() -> ApiException.conflicto("La franja no está habilitada"));
        ZonedDateTime ahora = ZonedDateTime.now(reloj);
        if (!fecha.isAfter(ahora.toLocalDate())) {
            throw ApiException.invalido("Elige una fecha posterior a hoy en Santiago");
        }
        // Confirmar el turno ya reservado no requiere un segundo cupo ni reinicia el plazo.
        if (fecha.equals(reservaActual)) return franja.etiqueta();
        if (!enPlazo(ahora, fecha, franja)) {
            throw ApiException.invalido("El retiro requiere al menos " + horas + " horas de anticipación");
        }
        Turno destino = turno(contratos.ocupacion(fecha, fecha), fecha, franja, cupo.getCapacidad(), ahora);
        if (destino.ocupados() >= destino.capacidad()) {
            throw ApiException.conflicto("La franja ya no tiene cupos. Elige otra fecha u horario.");
        }
        if (kilos.compareTo(destino.restantesKg()) > 0) {
            throw ApiException.conflicto("La carga supera los " + destino.restantesKg().stripTrailingZeros().toPlainString()
                    + " kg que quedan en el turno. Elige otra fecha u horario.");
        }
        return franja.etiqueta();
    }

    private boolean enPlazo(ZonedDateTime ahora, LocalDate fecha, Franja franja) {
        return fecha.isAfter(ahora.toLocalDate())
                && !fecha.atTime(franja.inicio).atZone(reloj.getZone()).isBefore(ahora.plusHours(horas));
    }

    private Turno turno(List<Ocupacion> registros, LocalDate fecha, Franja franja,
                        int capacidad, ZonedDateTime ahora) {
        int usados = 0;
        BigDecimal kilos = BigDecimal.ZERO;
        for (Ocupacion registro : registros) {
            if (!fecha.equals(registro.getFecha())) continue;
            // Por precaución una franja histórica desconocida cuenta en ambos turnos.
            if (Franja.reconocer(registro.getFranja()).orElse(franja) != franja) continue;
            usados++;
            // El esquema antiguo usa double. Convertir cada peso antes de sumarlo evita errores decimales.
            kilos = kilos.add(BigDecimal.valueOf(registro.getKilos()).max(BigDecimal.ZERO));
        }
        BigDecimal limite = carga.porTurno(franja);
        BigDecimal restantes = limite.subtract(kilos).max(BigDecimal.ZERO);
        boolean plazo = enPlazo(ahora, fecha, franja);
        int libres = plazo && restantes.signum() > 0 ? Math.max(0, capacidad - usados) : 0;
        return new Turno(fecha, franja.etiqueta(), capacidad, usados, libres, plazo, limite, kilos, restantes);
    }

    public boolean puedeIniciar(ContratoServicio c) {
        if (!c.getEstado().puedeIniciar() || c.getFechaProgramada() == null) return false;
        LocalDateTime ahora = LocalDateTime.now(reloj);
        return c.getFechaProgramada().equals(ahora.toLocalDate()) &&
                Franja.reconocer(c.getFormulario().getFranjaHoraria())
                        .filter(f -> !ahora.toLocalTime().isBefore(f.inicio) && ahora.toLocalTime().isBefore(f.fin))
                        .isPresent();
    }
}
