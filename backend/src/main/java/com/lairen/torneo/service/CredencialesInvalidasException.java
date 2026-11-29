package com.lairen.torneo.service;

/** Usuario o contraseña incorrectos. Mismo error en los dos casos, a propósito. La API responde 401. */
public class CredencialesInvalidasException extends RuntimeException {

    public CredencialesInvalidasException() {
        super("Usuario o contraseña incorrectos");
    }
}
