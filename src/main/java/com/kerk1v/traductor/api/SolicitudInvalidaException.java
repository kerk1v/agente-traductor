package com.kerk1v.traductor.api;

import java.util.List;

/**
 * La petición no cumple el contrato de entrada (campos obligatorios, longitudes, etc.).
 */
public class SolicitudInvalidaException extends RuntimeException {

    private final List<String> errores;

    public SolicitudInvalidaException(List<String> errores) {
        super(String.join("; ", errores));
        this.errores = List.copyOf(errores);
    }

    public List<String> errores() {
        return errores;
    }
}
