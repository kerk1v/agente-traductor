package com.kerk1v.traductor.api;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/**
 * Respuestas JSON coherentes para errores HTTP genéricos de JAX-RS (JSON mal formado,
 * método no permitido, tipo de contenido no soportado, recurso no encontrado...).
 */
@Provider
public class WebApplicationExceptionMapper implements ExceptionMapper<WebApplicationException> {

    @Override
    public Response toResponse(WebApplicationException excepcion) {
        Response original = excepcion.getResponse();
        int status = original != null ? original.getStatus() : 500;

        String mensaje = switch (status) {
            case 400 -> "Petición inválida: el cuerpo de la petición no es un JSON válido o no tiene el formato esperado.";
            case 404 -> "Recurso no encontrado.";
            case 405 -> "Método HTTP no permitido para este recurso.";
            case 415 -> "Tipo de contenido no soportado; envía la petición con Content-Type: application/json.";
            default -> "Error HTTP " + status + ".";
        };

        return Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .entity(ErrorResponse.de(mensaje))
                .build();
    }
}
