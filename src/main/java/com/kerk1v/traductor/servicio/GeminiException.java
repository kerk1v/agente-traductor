package com.kerk1v.traductor.servicio;

/**
 * Error al llamar al proveedor de traducción (Gemini). Lleva el código HTTP con el que el
 * servicio debe responder a su cliente.
 */
public class GeminiException extends RuntimeException {

    private final int status;

    public GeminiException(int status, String mensaje) {
        super(mensaje);
        this.status = status;
    }

    public int status() {
        return status;
    }
}
