package com.example.demo.repository;

import com.example.demo.model.AsignacionEstadio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AsignacionEstadioRepository extends JpaRepository<AsignacionEstadio, Long> {
    boolean existsByUsuario_IdAndEstadio_Id(Long usuarioId, int estadioId);
    void deleteByUsuario_IdAndEstadio_Id(Long usuarioId, int estadioId);
    boolean existsByUsuario_Id(Long usuarioId);

    @Query("select a.estadio.id from AsignacionEstadio a where a.usuario.id = :usuarioId")
    java.util.List<Integer> findEstadioIdsByUsuarioId(@Param("usuarioId") Long usuarioId);
}
