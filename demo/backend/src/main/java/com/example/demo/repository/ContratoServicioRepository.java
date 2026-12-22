package com.example.demo.repository;

import com.example.demo.entity.ContratoServicio;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import com.example.demo.entity.EstadoContrato;
import org.springframework.stereotype.Repository;

@Repository
public interface ContratoServicioRepository extends JpaRepository<ContratoServicio, Long> {
    Optional<ContratoServicio> findByCodigoSeguimiento(String codigoSeguimiento);
    @EntityGraph(attributePaths = {"cliente", "servicio.categoria", "formulario"})
    List<ContratoServicio> findByClienteIdOrderByIdDesc(Long clienteId);
    List<ContratoServicio> findByClienteId(Long clienteId);
    @EntityGraph(attributePaths = {"cliente", "servicio.categoria", "formulario"})
    List<ContratoServicio> findAllByOrderByIdDesc();
    @EntityGraph(attributePaths = {"cliente", "servicio.categoria", "formulario"})
    List<ContratoServicio> findByEstadoOrderByIdDesc(EstadoContrato estado);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from ContratoServicio c where c.id = :id")
    Optional<ContratoServicio> bloquear(@Param("id") Long id);
}
