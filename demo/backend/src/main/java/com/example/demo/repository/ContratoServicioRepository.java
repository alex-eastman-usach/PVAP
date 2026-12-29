package com.example.demo.repository;

import com.example.demo.entity.ContratoServicio;
import java.util.List;
import java.time.LocalDate;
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
    interface Ocupacion {
        LocalDate getFecha();
        String getFranja();
        long getCantidad();
    }

    @Query("""
        select coalesce(c.fechaProgramada, f.fechaPreferida) as fecha,
               f.franjaHoraria as franja, count(c) as cantidad
        from ContratoServicio c join c.formulario f
        where c.estado <> com.example.demo.entity.EstadoContrato.CANCELADO
          and coalesce(c.fechaProgramada, f.fechaPreferida) between :desde and :hasta
        group by coalesce(c.fechaProgramada, f.fechaPreferida), f.franjaHoraria
        """)
    List<Ocupacion> ocupacion(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);

    @EntityGraph(attributePaths = {"cliente", "formulario", "servicio.categoria"})
    @Query("""
        select c from ContratoServicio c join c.formulario f
        where c.estado <> com.example.demo.entity.EstadoContrato.CANCELADO
          and coalesce(c.fechaProgramada, f.fechaPreferida) between :desde and :hasta
        order by f.comuna, c.id
        """)
    List<ContratoServicio> visitas(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from ContratoServicio c where c.id = :id")
    Optional<ContratoServicio> bloquear(@Param("id") Long id);
}
