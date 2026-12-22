package com.example.demo.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "formularios_recoleccion")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FormularioRecoleccion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String direccionRetiro;

    @Column(nullable = false, length = 80)
    private String comuna;

    @Column(nullable = false)
    private LocalDate fechaPreferida;

    @Column(nullable = false, length = 50)
    private String franjaHoraria;

    @Column(nullable = false)
    private Double pesoEstimadoKg;

    @Column(length = 400)
    private String observaciones;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Frecuencia frecuencia;
}
