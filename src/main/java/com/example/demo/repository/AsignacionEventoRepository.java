package com.example.demo.repository;

import com.example.demo.model.AsignacionEvento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AsignacionEventoRepository extends JpaRepository<AsignacionEvento, Long> {
    boolean existsByUsuario_IdAndEvento_Id(Long usuarioId, int eventoId);
    void deleteByUsuario_IdAndEvento_Id(Long usuarioId, int eventoId);
    boolean existsByUsuario_Id(Long usuarioId);

    @Query("select a.evento.id from AsignacionEvento a where a.usuario.id = :usuarioId")
    java.util.List<Integer> findEventoIdsByUsuarioId(@Param("usuarioId") Long usuarioId);
}
