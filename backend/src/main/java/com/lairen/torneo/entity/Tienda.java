package com.lairen.torneo.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Las 3 tiendas son fijas: las inserta V1__init.sql. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Tienda extends EntidadBase {

    @Column(nullable = false, unique = true, length = 60)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, unique = true, length = 20)
    private ReglaEnum regla;
}
