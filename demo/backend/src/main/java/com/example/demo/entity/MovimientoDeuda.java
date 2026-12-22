package com.example.demo.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MovimientoDeuda {

    private Long id;

    private Long usuarioId;

    private Long contratoId;

    private TipoMovimientoDeuda tipo;

    private BigDecimal monto;

    private BigDecimal saldoResultante;

    private String detalle;

    private LocalDateTime fecha;
}
