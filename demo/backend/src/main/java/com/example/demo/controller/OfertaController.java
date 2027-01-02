package com.example.demo.controller;

import com.example.demo.dto.ApiDtos.Oferta;
import com.example.demo.service.CuentasService;
import com.example.demo.service.OfertaService;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/servicios")
public class OfertaController {
    private final OfertaService oferta;
    private final CuentasService cuentas;

    public OfertaController(OfertaService oferta, CuentasService cuentas) {
        this.oferta = oferta;
        this.cuentas = cuentas;
    }

    @GetMapping
    public List<Oferta> listar(Principal principal) {
        if(principal != null) {
            cuentas.obtener(principal.getName());
        }
        return oferta.listar();
    }

    @GetMapping("/{id}")
    public Oferta detalle(@PathVariable Long id, Principal principal) {
        if(principal != null) {
            cuentas.obtener(principal.getName());
        }
        return oferta.detalle(id);
    }
}
