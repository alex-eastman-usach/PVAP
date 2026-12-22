package com.example.demo.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ContratoServicio {

    private Long id;

    private String codigoSeguimiento;

    private LocalDateTime fechaContratacion = LocalDateTime.now();

    private BigDecimal montoTotal;

    private EstadoContrato estado = EstadoContrato.PENDIENTE_RECOLECCION;

    private Usuario cliente;

    private ServicioReciclaje servicio;

    private FormularioRecoleccion formulario;

    private LocalDate fechaProgramada;
    private String encargado;
    private String ruta;
    private BigDecimal pesoRealKg;
    private LocalDateTime fechaEfectiva;
    private String motivoCancelacion;
    private LocalDateTime fechaAceptacionPolitica;
    private String nombreServicioContratado;
    private String materialContratado;
    private BigDecimal tarifaAplicada;
    private String unidadAplicada;
}
