package com.kerk1v.traductor.api;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

/**
 * Métricas de rendimiento de la llamada a la API de Gemini.
 */
@Schema(description = "Métricas de rendimiento de la llamada a la API de Gemini")
public record Metricas(

        @Schema(description = "Tiempo en milisegundos que ha tardado la API de Gemini en responder, "
                + "desde el primer intento hasta recibir la respuesta (incluye reintentos y sus esperas)",
                example = "828")
        long tiempoGeminiMs,

        @Schema(description = "Número de intentos realizados contra la API de Gemini (1 si no hubo reintentos)",
                example = "1")
        int intentos) {
}
