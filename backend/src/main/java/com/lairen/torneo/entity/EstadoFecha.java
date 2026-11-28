package com.lairen.torneo.entity;

public enum EstadoFecha {
    PROXIMA,
    EN_CURSO,
    TERMINADA,
    /** La tienda no hizo su fecha esa semana: vale 0 para todos y no tiene TID. */
    NO_JUGADA
}
