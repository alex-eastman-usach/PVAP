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
                         List<Frecuencia> frecuencias) {}
    public record CrearContrato(
            @NotNull Long servicioId,
            @NotBlank @Size(max=80) String material,
            @NotNull @DecimalMin("0.01") @DecimalMax("100000") @Digits(integer=6, fraction=2) BigDecimal pesoEstimadoKg,
            @NotBlank @Size(max=200) String direccionRetiro,
            @NotBlank @Size(max=80) String comuna,
            @NotNull @FutureOrPresent LocalDate fechaPreferida,
            @NotBlank @Size(max=50) String franjaHoraria,
            @NotNull Frecuencia frecuencia,
            @Size(max=400) String observaciones,
            @NotNull TipoDocumento tipoDocumento,
            @Size(max=15) String rutReceptor,
            @Size(max=120) String razonSocialReceptor,
            @Size(max=120) String giro,
            @AssertTrue boolean aceptaPolitica) {}
    public record Programar(@NotNull @FutureOrPresent LocalDate fechaProgramada,
                            @NotBlank @Size(max=100) String encargado,
                            @Size(max=200) String ruta) {}
    public record CambiarEstado(@NotNull EstadoContrato estado, @Size(max=400) String motivo) {}
    public record Cerrar(@NotNull @DecimalMin("0") @DecimalMax("100000") @Digits(integer=6, fraction=2) BigDecimal pesoRealKg) {}
    public record Contrato(Long id, String codigo, LocalDateTime fechaContratacion, String cliente,
                           String servicio, String material, BigDecimal montoTotal, EstadoContrato estado,
                           String direccionRetiro, String comuna, LocalDate fechaPreferida,
                           String franjaHoraria, Double pesoEstimadoKg, Frecuencia frecuencia,
                           String observaciones, LocalDate fechaProgramada, String encargado,
                           String ruta, BigDecimal pesoRealKg, LocalDateTime fechaEfectiva,
                           String motivoCancelacion) {}
    public record Documento(Long id, String folio, TipoDocumento tipoDocumento,
                            LocalDateTime fechaEmision, BigDecimal neto, BigDecimal iva,
                            BigDecimal total, String estado, int intentos, String detalleRecepcion) {}
    public record Abonar(
            @NotNull(message = "Ingresa un monto")
            @DecimalMin(value = "1", message = "El abono debe ser mayor a 0")
            @DecimalMax(value = "9999999999", message = "Monto fuera del rango permitido")
            @Digits(integer = 10, fraction = 0, message = "Ingresa un monto entero en CLP")
            BigDecimal monto) {}
    public record Movimiento(Long id, Long contratoId, TipoMovimientoDeuda tipo,
                             BigDecimal monto, BigDecimal saldoResultante,
                             String detalle, LocalDateTime fecha) {}
    public record Deuda(Long usuarioId, BigDecimal saldoPendiente,
                        LocalDateTime actualizadoEn, List<Movimiento> movimientos) {}
}
