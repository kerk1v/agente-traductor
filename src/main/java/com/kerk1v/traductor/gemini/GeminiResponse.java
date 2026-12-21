package com.kerk1v.traductor.gemini;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Subconjunto de la respuesta de {@code generateContent} de Gemini.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record GeminiResponse(List<Candidato> candidates,
                             UsageMetadata usageMetadata,
                             PromptFeedback promptFeedback,
                             String modelVersion,
                             String responseId) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Candidato(Contenido content, String finishReason, Integer index) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Contenido(String role, List<Parte> parts) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Parte(String text, Boolean thought) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PromptFeedback(String blockReason) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record UsageMetadata(Integer promptTokenCount,
                                Integer candidatesTokenCount,
                                Integer totalTokenCount) {
    }
}
