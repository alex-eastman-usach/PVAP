package com.example.demo.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DocumentoTributarioSimulado {

    private Long id;

    private String folioSimulado;

    private TipoDocumento tipoDocumento = TipoDocumento.FACTURA_SIMULADA;

    private LocalDateTime fechaEmision;

    private BigDecimal montoNeto;

    private BigDecimal iva;

    private BigDecimal montoTotal;

    private String rutReceptor;

    private String razonSocialReceptor;

    private String estadoSiiSimulado = "PENDIENTE";

    private String giro;
    private Integer intentos = 0;
    private String detalleRecepcion;

    private ContratoServicio contrato;
}
