package com.digitalfix.catalogo.repository;

import com.digitalfix.catalogo.model.Repuesto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import java.util.Optional;

public interface RepuestoRepository extends JpaRepository<Repuesto, Integer> {
    boolean existsByCodigo(String codigo);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Repuesto r where r.id = :id")
    Optional<Repuesto> findByIdForUpdate(@Param("id") Integer id);
}
