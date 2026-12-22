package com.example.demo.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DeudaUsuario {

    private Long usuarioId;

    private BigDecimal saldoPendiente = BigDecimal.ZERO;

    private LocalDateTime actualizadoEn;
}
