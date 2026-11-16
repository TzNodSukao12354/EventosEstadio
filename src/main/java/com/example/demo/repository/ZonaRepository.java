package com.example.demo.repository;

import com.example.demo.model.Zona;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface ZonaRepository extends JpaRepository<Zona, Integer> {
    List<Zona> findByEstadioId(int estadioId);
    List<Zona> findByEstadioIdIn(List<Integer> estadioIds);
    List<Zona> findByEventoId(Integer eventoId);
    List<Zona> findByEventoIdIsNull();
    List<Zona> findByEstadioIdAndEventoIdIsNull(int estadioId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT z FROM Zona z WHERE z.id = :zonaId")
    Optional<Zona> findByIdForUpdate(@Param("zonaId") int zonaId);
}