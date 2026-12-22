package com.example.demo.service;

import com.example.demo.dto.ApiDtos.Oferta;
import com.example.demo.entity.*;
import com.example.demo.repository.ServicioReciclajeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Arrays;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class OfertaService {
    private final ServicioReciclajeRepository servicios;

    public OfertaService(ServicioReciclajeRepository servicios) {
        this.servicios = servicios;
    }

    public List<Oferta> listar() {
        return servicios.findByEstado(EstadoServicio.ACTIVO).stream().map(this::dto).toList();
    }

    public Oferta detalle(Long id) {
        return dto(activo(id));
    }

    public ServicioReciclaje activo(Long id) {
        return servicios.findById(id).filter(s -> s.getEstado() == EstadoServicio.ACTIVO)
                .orElseThrow(ApiException::inexistente);
    }

    public Oferta dto(ServicioReciclaje servicio) {
        return new Oferta(servicio.getId(), servicio.getNombre(), servicio.getDescripcion(),
                servicio.getCategoria().getNombre(), servicio.getPrecioBase(),
                servicio.getUnidadMedida(), valores(servicio.getCobertura()),
                valores(servicio.getFrecuenciasDisponibles()).stream().map(Frecuencia::valueOf).toList());
    }

    private List<String> valores(String texto) {
        return texto == null || texto.isBlank() ? List.of() : Arrays.stream(texto.split("\\|")).map(String::trim).toList();
    }
}
