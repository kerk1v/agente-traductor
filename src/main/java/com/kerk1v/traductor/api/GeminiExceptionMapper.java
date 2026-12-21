package com.kerk1v.traductor.api;

import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

import com.kerk1v.traductor.servicio.GeminiException;

/**
 * Traduce los fallos de Gemini a una respuesta JSON con el código HTTP adecuado para el cliente.
 */
@Provider
public class GeminiExceptionMapper implements ExceptionMapper<GeminiException> {

    @Override
    public Response toResponse(GeminiException excepcion) {
        Response.ResponseBuilder respuesta = Response.status(excepcion.status())
                .type(MediaType.APPLICATION_JSON)
                .entity(ErrorResponse.de(excepcion.getMessage()));
        if (excepcion.status() == 503) {
            respuesta.header(HttpHeaders.RETRY_AFTER, "5");
        }
        return respuesta.build();
    }
}
