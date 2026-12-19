package com.example.demo.repository;

import com.example.demo.entity.CategoriaMaterial;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CategoriaMaterialRepository extends JpaRepository<CategoriaMaterial, Long> {
    Optional<CategoriaMaterial> findByNombreIgnoreCase(String nombre);
}
