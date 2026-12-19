package com.example.demo.repository;

import com.example.demo.entity.DocumentoTributarioSimulado;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DocumentoTributarioSimuladoRepository extends JpaRepository<DocumentoTributarioSimulado, Long> {
    Optional<DocumentoTributarioSimulado> findByContratoId(Long contratoId);
}
