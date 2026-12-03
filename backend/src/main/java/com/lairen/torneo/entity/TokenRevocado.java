package com.lairen.torneo.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Un JWT cerrado con "Salir" antes de vencer (V8). Se guarda solo hasta que vence: después ya no
 * hace falta, porque Spring lo rechaza por vencido.
 */
@Entity
@Table(name = "token_revocado")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TokenRevocado {

    @Id
    @Column(length = 64)
    private String jti;

    @Column(name = "expira_en", nullable = false)
    private Instant expiraEn;

    public TokenRevocado(String jti, Instant expiraEn) {
        this.jti = jti;
        this.expiraEn = expiraEn;
    }
}
