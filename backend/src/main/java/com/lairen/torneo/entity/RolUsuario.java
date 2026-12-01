package com.lairen.torneo.entity;

/** Qué puede hacer un usuario del panel. */
public enum RolUsuario {
    /** Todo el panel. Los admins salen de las variables de entorno. */
    ADMIN,
    /** Solo las fechas de su tienda. Los crea un admin. */
    TIENDA
}
