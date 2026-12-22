package com.example.demo.service;

import com.example.demo.entity.Usuario;
import com.example.demo.repository.UsuarioRepository;
import com.example.demo.dto.ApiDtos.Sesion;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

@Service
public class CuentasService implements UserDetailsService {
    private final UsuarioRepository usuarios;

    public CuentasService(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) {
        Usuario usuario = usuarios.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> new UsernameNotFoundException("Cuenta no disponible"));
        return User.withUsername(usuario.getEmail())
                .password(usuario.getPassword())
                .roles(usuario.getRol().name())
                .disabled(!Boolean.TRUE.equals(usuario.getActivo()))
                .accountLocked(bloqueada(usuario))
                .build();
    }

    @Transactional(readOnly = true)
    public Usuario obtener(String email) {
        Usuario usuario = usuarios.findByEmailIgnoreCase(email).orElseThrow(ApiException::prohibido);
        if (!Boolean.TRUE.equals(usuario.getActivo()) || bloqueada(usuario)) {
            throw ApiException.prohibido();
        }
        return usuario;
    }

    public Sesion sesion(String email) {
        Usuario usuario = obtener(email);
        return new Sesion(usuario.getId(), usuario.getNombre(), usuario.getEmail(), usuario.getRol());
    }

    @Transactional
    public void registrarFallo(String email) {
        if (email == null || email.length() > 120) return;
        usuarios.bloquearPorEmail(email.trim()).ifPresent(usuario -> {
            if (!Boolean.TRUE.equals(usuario.getActivo()) || bloqueada(usuario)) return;
            int intentos = usuario.getBloqueadoHasta() != null || usuario.getIntentosFallidos() == null
                    ? 0 : usuario.getIntentosFallidos();
            usuario.setBloqueadoHasta(null);
            usuario.setIntentosFallidos(intentos + 1);
            if (intentos + 1 >= 5) {
                usuario.setBloqueadoHasta(LocalDateTime.now().plusMinutes(15));
            }
            usuarios.save(usuario);
        });
    }

    @Transactional
    public void registrarExito(String email) {
        usuarios.bloquearPorEmail(email).ifPresent(usuario -> {
            if (!bloqueada(usuario)) {
                usuario.setIntentosFallidos(0);
                usuario.setBloqueadoHasta(null);
                usuarios.save(usuario);
            }
        });
    }

    private boolean bloqueada(Usuario usuario) {
        return usuario.getBloqueadoHasta() != null && usuario.getBloqueadoHasta().isAfter(LocalDateTime.now());
    }
}
