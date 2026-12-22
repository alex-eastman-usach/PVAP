package com.example.demo.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "documentos_tributarios_simulados")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DocumentoTributarioSimulado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String folioSimulado;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoDocumento tipoDocumento = TipoDocumento.FACTURA_SIMULADA;

    private LocalDateTime fechaEmision;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal montoNeto;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal iva;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal montoTotal;

    @Column(nullable = false, length = 15)
    private String rutReceptor;

    @Column(nullable = false, length = 120)
    private String razonSocialReceptor;

    @Column(nullable = false, length = 30)
    private String estadoSiiSimulado = "PENDIENTE";

    @Column(length = 120)
    private String giro;
    private Integer intentos = 0;
    @Column(length = 200)
    private String detalleRecepcion;

    @OneToOne(optional = false)
    @JoinColumn(name = "contrato_id", nullable = false, unique = true)
    private ContratoServicio contrato;
}
