package com.example.demo.dto;

import com.example.demo.entity.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class ApiDtos {
    private ApiDtos() {}

    public record Sesion(Long id, String nombre, String email, RolUsuario rol) {}
    public record Oferta(Long id, String nombre, String descripcion, String material,
                         BigDecimal tarifa, String unidad, List<String> comunas,
                         List<Frecuencia> frecuencias, BigDecimal maxKg, String detalleMaterial) {}
    public record CrearContrato(
            @NotNull Long servicioId,
            @NotBlank @Size(max=80) String material,
            @NotNull @DecimalMin("0.01") @DecimalMax("100000") @Digits(integer=6, fraction=2) BigDecimal pesoEstimadoKg,
            @NotBlank @Size(max=200) String direccionRetiro,
            @NotBlank @Size(max=80) String comuna,
            @NotNull LocalDate fechaPreferida,
            @NotBlank @Size(max=50) String franjaHoraria,
            @NotNull Frecuencia frecuencia,
            @Size(max=400) String observaciones,
            @NotNull TipoDocumento tipoDocumento,
            @Size(max=15) String rutReceptor,
            @Size(max=120) String razonSocialReceptor,
            @Size(max=120) String giro,
            @AssertTrue boolean aceptaPolitica) {}
    public record Programar(@NotNull LocalDate fechaProgramada,
                            @NotBlank @Size(max=100) String encargado,
                            @Size(max=200) String ruta) {}
    public record CambiarEstado(@NotNull EstadoContrato estado, @Size(max=400) String motivo) {}
    public record Cerrar(@NotNull @DecimalMin("0.01") @DecimalMax("100000") @Digits(integer=6, fraction=2) BigDecimal pesoRealKg) {}
    public record SolicitarCancelacion(@NotBlank @Size(max=400) String motivo) {}
    public record ResolverCancelacion(boolean aprobar, @Size(max=400) String respuesta) {}
    public record Contrato(Long id, String codigo, LocalDateTime fechaContratacion, String cliente,
                           String servicio, String material, BigDecimal montoTotal, EstadoContrato estado,
                           String direccionRetiro, String comuna, LocalDate fechaPreferida,
                           String franjaHoraria, Double pesoEstimadoKg, Frecuencia frecuencia,
                           String observaciones, LocalDate fechaProgramada, String encargado,
                           String ruta, BigDecimal pesoRealKg, LocalDateTime fechaEfectiva,
                           String motivoCancelacion, boolean puedeIniciar, LocalDate fechaTermino, boolean solicitudCancelacion, String motivoSolicitudCancelacion, String respuestaCancelacion) {}
    public record Disponibilidad(LocalDate hoy, int anticipacionHoras, List<Turno> turnos) {}
    public record Turno(LocalDate fecha, String franja, int capacidad, long ocupados,
                        int disponibles, boolean enPlazo, BigDecimal limiteKg,
                        BigDecimal reservadosKg, BigDecimal restantesKg) {}
    public record Visita(Long id, String codigo, LocalDate fecha, String franja, EstadoContrato estado,
                          String cliente, String direccion, String comuna, String material,
                          Double kilos, String encargado) {}
    public record Agenda(Disponibilidad disponibilidad, List<Visita> visitas) {}
    public record Documento(Long id, String folio, TipoDocumento tipoDocumento,
                            LocalDateTime fechaEmision, BigDecimal neto, BigDecimal iva,
                            BigDecimal total, String estado, int intentos, String detalleRecepcion,
                            Long contratoId, String codigo, String cliente, String receptor,
                            String rutReceptor, String giro,
                            LocalDateTime fechaContratacion, List<IntentoRecepcion> historial) {}
}
