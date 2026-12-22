package com.kerk1v.traductor.api;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

/**
 * Respuesta con la traducción completa y la versión abreviada para el tique de TPV.
 */
@Schema(description = "Traducción completa y traducción abreviada para tique de TPV, en catalán y en euskera")
public record TraduccionResponse(

        @Schema(description = "Nombre original del producto en español, recortado de espacios al principio y al final")
        String nombre,

        @Schema(description = "Traducción completa e íntegra del nombre del producto, para etiqueta, ficha de producto o web")
        TextosBilingues traduccionCompleta,

        @Schema(description = "Traducción abreviada y sensata para la línea de un tique de TPV (una línea, mayúsculas, longitud limitada)")
        TextosBilingues traduccionTicket,

        @Schema(description = "Modelo de Gemini que ha generado la traducción", example = "gemini-3.5-flash-lite")
        String modelo,

        @Schema(description = "Consumo de tokens informado por Gemini; puede ser null si el proveedor no lo devuelve")
        Consumo consumo,

        @Schema(description = "Métricas de rendimiento: tiempo de respuesta de la API de Gemini y número de intentos")
        Metricas metricas) {
}
