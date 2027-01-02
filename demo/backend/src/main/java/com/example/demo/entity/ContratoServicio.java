package com.example.demo.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "contratos_servicio")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ContratoServicio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String codigoSeguimiento;

    @Column(nullable = false)
    private LocalDateTime fechaContratacion;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal montoTotal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EstadoContrato estado = EstadoContrato.PENDIENTE_RECOLECCION;

    @ManyToOne(optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Usuario cliente;

    @ManyToOne(optional = false)
    @JoinColumn(name = "servicio_id", nullable = false)
    private ServicioReciclaje servicio;

    @OneToOne(optional = false, cascade = CascadeType.ALL)
    @JoinColumn(name = "formulario_id", nullable = false, unique = true)
    private FormularioRecoleccion formulario;

    private LocalDate fechaProgramada;
    @Column(length = 100)
    private String encargado;
    @Column(length = 200)
    private String ruta;
    @Column(precision = 9, scale = 2)
    private BigDecimal pesoRealKg;
    private LocalDateTime fechaEfectiva;
    @Column(length = 400)
    private String motivoCancelacion;
    private LocalDateTime fechaAceptacionPolitica;
    @Column(length = 120)
    private String nombreServicioContratado;
    @Column(length = 80)
    private String materialContratado;
    @Column(precision = 12, scale = 2)
    private BigDecimal tarifaAplicada;
    @Column(length = 40)
    private String unidadAplicada;

    private LocalDate fechaTermino;

    @Column(nullable = false)
    private boolean solicitudCancelacion = false;

    @Column(length = 400)
    private String motivoSolicitudCancelacion;

    @Column(length = 400)
    private String respuestaCancelacion;
}
