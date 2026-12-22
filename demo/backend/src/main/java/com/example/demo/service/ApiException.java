package com.example.demo.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class ApiException extends ResponseStatusException {
    public ApiException(HttpStatus status, String message) {
        super(status, message);
    }
    public static ApiException invalido(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, message);
    }
    public static ApiException conflicto(String message) {
        return new ApiException(HttpStatus.CONFLICT, message);
    }
    public static ApiException inexistente() {
        return new ApiException(HttpStatus.NOT_FOUND, "Recurso no encontrado");
    }
    public static ApiException prohibido() {
        return new ApiException(HttpStatus.FORBIDDEN, "Acceso no autorizado");
    }
}
