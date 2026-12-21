package com.kerk1v.traductor.api;

import java.util.List;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

/**
 * Cuerpo JSON que devuelve el servicio ante cualquier error.
 */
@Schema(description = "Respuesta de error del servicio")
public record ErrorResponse(

        @Schema(description = "Mensaje de error legible", example = "Petición inválida")
        String error,

        @Schema(description = "Lista de detalles o errores de validación concretos")
        List<String> detalles) {

    public static ErrorResponse de(String error) {
        return new ErrorResponse(error, List.of());
    }

    public static ErrorResponse de(String error, List<String> detalles) {
        return new ErrorResponse(error, List.copyOf(detalles));
    }
}
