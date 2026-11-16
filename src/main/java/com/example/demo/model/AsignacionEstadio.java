package com.example.demo.model;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "asignaciones_estadio",
        uniqueConstraints = @UniqueConstraint(columnNames = {"usuario_id", "estadio_id"}))
public class AsignacionEstadio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "estadio_id", nullable = false)
    private Estadio estadio;

    protected AsignacionEstadio() {
    }

    public AsignacionEstadio(Usuario usuario, Estadio estadio) {
        this.usuario = usuario;
        this.estadio = estadio;
    }
}
