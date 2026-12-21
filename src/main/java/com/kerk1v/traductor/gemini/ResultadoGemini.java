package com.kerk1v.traductor.gemini;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import com.kerk1v.traductor.api.TextosBilingues;

/**
 * Estructura del JSON que Gemini devuelve en el texto del candidato.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ResultadoGemini(TextosBilingues completa, TextosBilingues ticket) {
}
