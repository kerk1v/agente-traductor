package com.kerk1v.traductor.api;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/**
 * Convierte los errores de validación en un 400 con cuerpo JSON.
 */
@Provider
public class SolicitudInvalidaExceptionMapper implements ExceptionMapper<SolicitudInvalidaException> {

    @Override
    public Response toResponse(SolicitudInvalidaException excepcion) {
        return Response.status(Response.Status.BAD_REQUEST)
                .type(MediaType.APPLICATION_JSON)
                .entity(ErrorResponse.de("Petición inválida", excepcion.errores()))
                .build();
    }
}
