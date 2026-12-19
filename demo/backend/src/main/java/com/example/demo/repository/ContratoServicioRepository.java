package com.example.demo.repository;

import com.example.demo.entity.ContratoServicio;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ContratoServicioRepository extends JpaRepository<ContratoServicio, Long> {
    Optional<ContratoServicio> findByCodigoSeguimiento(String codigoSeguimiento);
    List<ContratoServicio> findByClienteId(Long clienteId);
}
