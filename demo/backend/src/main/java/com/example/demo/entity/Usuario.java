package com.example.demo.entity;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Usuario {

    private Long id;

    private String nombre;

    private String rut;

    private String email;

    @ToString.Exclude
    private String password;

    private RolUsuario rol;

    private Boolean activo = true;

    private Integer intentosFallidos = 0;
    private LocalDateTime bloqueadoHasta;
}
