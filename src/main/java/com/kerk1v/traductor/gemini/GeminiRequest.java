package com.kerk1v.traductor.gemini;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Cuerpo de la petición {@code generateContent} de Gemini.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record GeminiRequest(List<GeminiContent> contents,
                            GeminiContent systemInstruction,
                            GenerationConfig generationConfig) {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record GeminiContent(String role, List<GeminiPart> parts) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record GeminiPart(String text) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record GenerationConfig(Double temperature,
                                   String responseMimeType,
                                   EsquemaRespuesta responseSchema) {
    }
}
