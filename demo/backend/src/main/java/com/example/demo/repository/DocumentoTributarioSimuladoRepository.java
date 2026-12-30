package com.example.demo.repository;

import com.example.demo.entity.DocumentoTributarioSimulado;
import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DocumentoTributarioSimuladoRepository extends JpaRepository<DocumentoTributarioSimulado, Long> {
    @EntityGraph(attributePaths = {"contrato.cliente"})
    List<DocumentoTributarioSimulado> findAllByOrderByIdDesc();

    @EntityGraph(attributePaths = {"contrato.cliente"})
    List<DocumentoTributarioSimulado> findByContratoClienteIdOrderByIdDesc(Long clienteId);

    Optional<DocumentoTributarioSimulado> findByContratoId(Long contratoId);
}
