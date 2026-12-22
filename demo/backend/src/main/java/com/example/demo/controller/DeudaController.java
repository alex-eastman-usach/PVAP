package com.example.demo.controller;

import com.example.demo.dto.ApiDtos.Abonar;
import com.example.demo.dto.ApiDtos.Deuda;
import com.example.demo.service.DeudaService;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/deudas")
public class DeudaController {
    private final DeudaService deudas;

    public DeudaController(DeudaService deudas) {
        this.deudas = deudas;
    }

    @GetMapping
    public Deuda detalle(Principal principal) {
        return deudas.detalle(principal.getName());
    }

    @PostMapping("/abonar")
    public Deuda abonar(Principal principal, @Valid @RequestBody Abonar entrada) {
        return deudas.abonar(principal.getName(), entrada.monto());
    }

    @PostMapping("/pagar-todo")
    public Deuda pagarTodo(Principal principal) {
        return deudas.pagarTodo(principal.getName());
    }
}
