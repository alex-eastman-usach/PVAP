package com.example.demo.controller;

import com.example.demo.dto.ApiDtos.Sesion;
import com.example.demo.service.CuentasService;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final CuentasService cuentas;

    public AuthController(CuentasService cuentas) {
        this.cuentas = cuentas;
    }

    @GetMapping("/csrf")
    public CsrfToken csrf(CsrfToken token) {
        return token;
    }

    @GetMapping("/me")
    public Sesion me(Principal principal) {
        return cuentas.sesion(principal.getName());
    }
}
