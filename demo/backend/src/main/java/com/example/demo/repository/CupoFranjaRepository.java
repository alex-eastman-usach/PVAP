package com.example.demo.repository;

import com.example.demo.entity.CupoFranja;
import com.example.demo.entity.Franja;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;

public interface CupoFranjaRepository extends JpaRepository<CupoFranja, Franja> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CupoFranja> findByFranja(Franja franja);
}
