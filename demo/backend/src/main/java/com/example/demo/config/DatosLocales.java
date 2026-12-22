package com.example.demo.config;

import com.example.demo.entity.*;
import com.example.demo.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;

@Component
@Profile("local")
public class DatosLocales implements CommandLineRunner {
    private final UsuarioRepository usuarios;
    private final CategoriaMaterialRepository categorias;
    private final ServicioReciclajeRepository servicios;
    private final PasswordEncoder encoder;
    private final String password;

    public DatosLocales(UsuarioRepository usuarios, CategoriaMaterialRepository categorias,
                        ServicioReciclajeRepository servicios, PasswordEncoder encoder,
                        @Value("${PVAP_DEMO_PASSWORD}") String password) {
        this.usuarios = usuarios;
        this.categorias = categorias;
        this.servicios = servicios;
        this.encoder = encoder;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!password.matches("(?=.*[A-Za-z])(?=.*[0-9]).{8,72}")) {
            throw new IllegalArgumentException("PVAP_DEMO_PASSWORD requiere 8–72 caracteres, letras y números");
        }
        usuario("Cliente Demo", "cliente@pvap.test", "11.111.111-1", RolUsuario.CLIENTE);
        usuario("Segundo Cliente", "cliente2@pvap.test", "22.222.222-2", RolUsuario.CLIENTE);
        usuario("Administrador Demo", "admin@pvap.test", "33.333.333-3", RolUsuario.ADMINISTRADOR);
        servicio("Papel", "Recolección de papel", "120", "kg", "UNICA|SEMANAL|MENSUAL");
        servicio("Cartón", "Recolección de cartón", "100", "kg", "UNICA|SEMANAL|MENSUAL");
        servicio("Plástico", "Recolección de plástico", "180", "kg", "UNICA|SEMANAL|MENSUAL");
        servicio("Aceite", "Recolección de aceite", "9000", "retiro", "UNICA|MENSUAL");
        servicio("Químico", "Recolección de químicos", "15000", "retiro", "UNICA");
    }

    private void usuario(String nombre, String email, String rut, RolUsuario rol) {
        if (usuarios.findByEmailIgnoreCase(email).isPresent()) return;
        Usuario u = new Usuario();
        u.setNombre(nombre);
        u.setEmail(email);
        u.setRut(rut);
        u.setRol(rol);
        u.setPassword(encoder.encode(password));
        usuarios.save(u);
    }

    private void servicio(String material, String nombre, String precio, String unidad, String frecuencias) {
        if (servicios.findByNombre(nombre).isPresent()) return;
        CategoriaMaterial categoria = categorias.findByNombreIgnoreCase(material).orElseGet(() -> {
            CategoriaMaterial c = new CategoriaMaterial();
            c.setNombre(material);
            return categorias.save(c);
        });
        ServicioReciclaje s = new ServicioReciclaje();
        s.setCategoria(categoria);
        s.setNombre(nombre);
        s.setDescripcion("Retiro de " + material.toLowerCase() + " en comunas de la Región Metropolitana.");
        s.setPrecioBase(new BigDecimal(precio));
        s.setUnidadMedida(unidad);
        s.setCobertura("Santiago|Estación Central|Maipú|Providencia|Ñuñoa");
        s.setFrecuenciasDisponibles(frecuencias);
        servicios.save(s);
    }
}
