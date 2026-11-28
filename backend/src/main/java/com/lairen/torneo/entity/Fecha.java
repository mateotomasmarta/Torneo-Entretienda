package com.lairen.torneo.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.time.Instant;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Un torneo de TopDeck jugado en una tienda, dentro de una semana.
 * Si la tienda no jugó esa semana, la fecha queda en estado NO_JUGADA y sin TID.
 */
@Entity
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Fecha extends EntidadBase {

    /** ID del torneo en TopDeck. Null solo si la fecha es NO_JUGADA. */
    @Column(unique = true, length = 100)
    private String tid;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tienda_id")
    private Tienda tienda;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "semana_id")
    private Semana semana;

    private LocalDate dia;

    /** Hora de inicio según TopDeck (startDate). Null si TopDeck no la informa. */
    private Instant inicio;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoFecha estado;

    /** True cuando se hizo la última sincronización después de terminar (RF-05). */
    @Column(nullable = false)
    private boolean definitiva;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cargada_por_id")
    private Usuario cargadaPor;

    @Column(name = "ultima_sincronizacion")
    private Instant ultimaSincronizacion;

    /** Fecha de un torneo de TopDeck. */
    public Fecha(String tid, Tienda tienda, Semana semana, EstadoFecha estado, Usuario cargadaPor) {
        this.tid = tid;
        this.tienda = tienda;
        this.semana = semana;
        this.estado = estado;
        this.cargadaPor = cargadaPor;
    }

    /** Fecha que la tienda no jugó esa semana (RF-09). */
    public static Fecha noJugada(Tienda tienda, Semana semana, Usuario cargadaPor) {
        Fecha fecha = new Fecha(null, tienda, semana, EstadoFecha.NO_JUGADA, cargadaPor);
        fecha.definitiva = true;
        return fecha;
    }
}
