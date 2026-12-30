package com.example.demo.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.time.LocalDateTime;

@Embeddable
public record IntentoRecepcion(@Column(nullable = false) int numero,
                               LocalDateTime fecha,
                               @Column(length = 30, nullable = false) String estado,
                               @Column(length = 200) String detalle) {}
