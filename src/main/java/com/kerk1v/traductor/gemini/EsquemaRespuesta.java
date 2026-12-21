package com.kerk1v.traductor.gemini;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Subconjunto del esquema OpenAPI que acepta Gemini en {@code responseSchema} para forzar
 * una salida JSON estructurada.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record EsquemaRespuesta(String type,
                               Map<String, EsquemaRespuesta> properties,
                               List<String> required) {

    public static EsquemaRespuesta cadena() {
        return new EsquemaRespuesta("STRING", null, null);
    }

    public static EsquemaRespuesta objeto(Map<String, EsquemaRespuesta> propiedades, String... requeridos) {
        return new EsquemaRespuesta("OBJECT", propiedades, List.of(requeridos));
    }
}
