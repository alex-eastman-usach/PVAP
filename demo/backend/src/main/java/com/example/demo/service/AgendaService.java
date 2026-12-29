package com.example.demo.service;

import com.example.demo.dto.ApiDtos.*;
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

    public AgendaService(CupoFranjaRepository cupos, ContratoServicioRepository contratos, Clock reloj,
                         @Value("${pvap.agenda.anticipacion-horas}") int horas) {
        if (horas < 0) throw new IllegalArgumentException("La anticipación no puede ser negativa");
        this.cupos = cupos;
        this.contratos = contratos;
        this.reloj = reloj;
        this.horas = horas;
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
                long usados = ocupados(registros, fecha, franja);
                boolean plazo = enPlazo(ahora, fecha, franja);
                int libres = plazo ? (int) Math.max(0, capacidad - usados) : 0;
                turnos.add(new Turno(fecha, franja.etiqueta(), capacidad, usados, libres, plazo));
            }
        }
        return new Disponibilidad(ahora.toLocalDate(), horas, turnos);
    }

    // El bloqueo se mantiene hasta que la transacción de alta o traslado confirme el contrato.
    @Transactional(propagation = Propagation.MANDATORY)
    public String reservar(LocalDate fecha, String texto, LocalDate reservaActual) {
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
        if (ocupados(contratos.ocupacion(fecha, fecha), fecha, franja) >= cupo.getCapacidad()) {
            throw ApiException.conflicto("La franja ya no tiene cupos. Elige otra fecha u horario.");
        }
        return franja.etiqueta();
    }

    private boolean enPlazo(ZonedDateTime ahora, LocalDate fecha, Franja franja) {
        return fecha.isAfter(ahora.toLocalDate())
                && !fecha.atTime(franja.inicio).atZone(reloj.getZone()).isBefore(ahora.plusHours(horas));
    }

    private long ocupados(List<Ocupacion> registros, LocalDate fecha, Franja franja) {
        return registros.stream().filter(r -> fecha.equals(r.getFecha()))
                // Un dato histórico sin horario identificable consume capacidad en ambos turnos.
                .filter(r -> Franja.reconocer(r.getFranja()).orElse(franja) == franja)
                .mapToLong(Ocupacion::getCantidad).sum();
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
