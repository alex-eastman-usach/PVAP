package com.example.demo.repository;

import com.example.demo.entity.EstadoServicio;
import com.example.demo.entity.ServicioReciclaje;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.stereotype.Repository;

@Repository
public interface ServicioReciclajeRepository extends JpaRepository<ServicioReciclaje, Long> {
    @EntityGraph(attributePaths = "categoria")
    List<ServicioReciclaje> findByEstado(EstadoServicio estado);
    java.util.Optional<ServicioReciclaje> findByNombre(String nombre);
    List<ServicioReciclaje> findByCategoriaId(Long categoriaId);
}
