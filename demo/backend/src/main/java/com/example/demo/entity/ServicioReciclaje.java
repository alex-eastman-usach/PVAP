package com.example.demo.entity;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ServicioReciclaje {

    private Long id;

    private String nombre;

    private String descripcion;

    private BigDecimal precioBase;

    private String unidadMedida;

    private EstadoServicio estado = EstadoServicio.ACTIVO;

    private CategoriaMaterial categoria;

    private String cobertura;

    private String frecuenciasDisponibles;
}
