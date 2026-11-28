package com.lairen.torneo.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Jugador identificado por su ID de TopDeck (RF-06). */
@Entity
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Jugador extends EntidadBase {

    @Column(name = "topdeck_id", nullable = false, unique = true, length = 100)
    private String topdeckId;

    @Column(nullable = false, length = 200)
    private String nombre;

    /** Si no es null, este registro se trata como el jugador destino en todos los cálculos (merge). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "unido_a_id")
    private Jugador unidoA;

    public Jugador(String topdeckId, String nombre) {
        this.topdeckId = topdeckId;
        this.nombre = nombre;
    }
}
