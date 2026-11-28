package com.lairen.torneo.client;

/** TopDeck respondió 404: el TID o el link no existen. No se reintenta (RNF-04). */
public class TorneoNoEncontradoException extends TopDeckException {

    public TorneoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
