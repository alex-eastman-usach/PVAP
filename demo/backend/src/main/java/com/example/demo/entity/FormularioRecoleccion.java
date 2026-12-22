package com.example.demo.entity;

import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FormularioRecoleccion {

    private Long id;

    private String direccionRetiro;

    private String comuna;

    private LocalDate fechaPreferida;

    private String franjaHoraria;

    private Double pesoEstimadoKg;

    private String observaciones;

    private Frecuencia frecuencia;
}
