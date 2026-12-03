package com.lairen.torneo.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Usuario del panel. Los admins (hasta 2) se crean al arrancar desde las variables de entorno (T7);
 * los de tienda los crea un admin y solo manejan las fechas de su tienda (V6).
 */
@Entity
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Usuario extends EntidadBase {

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private RolUsuario rol = RolUsuario.ADMIN;

    /** Solo para los usuarios de tienda. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tienda_id")
    private Tienda tienda;

    /**
     * Va en cada token (claim "ver"): si cambia, los tokens emitidos antes dejan de valer (V8).
     * Se incrementa con {@link #invalidarTokens()}.
     */
    @Setter(AccessLevel.NONE)
    @Column(name = "version_token", nullable = false)
    private int versionToken;

    /** Un admin. */
    public Usuario(String username, String passwordHash) {
        this.username = username;
        this.passwordHash = passwordHash;
    }

    /** Un usuario de tienda. */
    public static Usuario deTienda(String username, String passwordHash, Tienda tienda) {
        Usuario u = new Usuario(username, passwordHash);
        u.rol = RolUsuario.TIENDA;
        u.tienda = tienda;
        return u;
    }

    public boolean esAdmin() {
        return rol == RolUsuario.ADMIN;
    }

    /** Corta todas las sesiones abiertas: los tokens ya emitidos dejan de valer en el próximo pedido. */
    public void invalidarTokens() {
        versionToken++;
    }
}
