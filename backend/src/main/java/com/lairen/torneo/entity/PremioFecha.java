package com.lairen.torneo.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** El premio de un puesto en una fecha (V7). Texto libre: cada tienda da lo suyo. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PremioFecha extends EntidadBase {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fecha_id")
    private Fecha fecha;

    @Column(nullable = false)
    private Integer posicion;

    @Column(nullable = false, length = 120)
    private String descripcion;

    public PremioFecha(Fecha fecha, int posicion, String descripcion) {
        this.fecha = fecha;
        this.posicion = posicion;
        this.descripcion = descripcion;
    }
}
