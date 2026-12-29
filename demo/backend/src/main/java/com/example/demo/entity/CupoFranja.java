package com.example.demo.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "cupos_franja")
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class CupoFranja {
    @Id
    @Enumerated(EnumType.STRING)
    @Column(length = 12)
    private Franja franja;

    @Column(nullable = false)
    private int capacidad;
}
