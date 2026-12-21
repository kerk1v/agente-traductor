package com.kerk1v.traductor.api;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

/**
 * Tokens consumidos en la llamada al modelo, tal y como los informa Gemini.
 */
@Schema(description = "Consumo de tokens informado por Gemini para la petición")
public record Consumo(

        @Schema(description = "Tokens de entrada (prompt)", example = "120")
        Integer tokensEntrada,

        @Schema(description = "Tokens de salida (respuesta)", example = "180")
        Integer tokensSalida,

        @Schema(description = "Tokens totales", example = "300")
        Integer tokensTotales) {
}
