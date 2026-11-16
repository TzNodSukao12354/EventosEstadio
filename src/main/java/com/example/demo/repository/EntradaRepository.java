package com.example.demo.repository;

import com.example.demo.model.Entrada;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.List;

@Repository
public interface EntradaRepository extends JpaRepository<Entrada, Integer> {

    List<Entrada> findByUsuarioPropietario(String usuarioPropietario);

    List<Entrada> findByUsuarioPropietarioOrCorreoElectronico(String usuarioPropietario, String correoElectronico);

    // Consulta JPQL con parámetro posicional (?1)
    @Query("SELECT e FROM Entrada e WHERE e.documentoUsuario = ?1")
    List<Entrada> buscarEntradasPorDocumento(String documento);

    /**
     * Busca una entrada por su token único del QR.
     */
    Entrada findByTicketToken(String ticketToken);

    /**
     * Busca una entrada por ID con lock pesimista para evitar doble uso concurrente.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Entrada e WHERE e.id = :id")
    Optional<Entrada> findByIdForUpdate(@Param("id") int id);
}