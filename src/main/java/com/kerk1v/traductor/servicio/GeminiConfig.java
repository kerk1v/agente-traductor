package com.kerk1v.traductor.servicio;

import java.util.Optional;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

/**
 * Configuración del servicio (prefijo {@code gemini.*} en application.properties).
 */
@ConfigMapping(prefix = "gemini")
public interface GeminiConfig {

    /** API key de Google Gemini. Se inyecta desde la variable de entorno GEMINI_API_KEY; vacía si no está definida. */
    Optional<String> apiKey();

    /** Modelo de Gemini a usar. */
    @WithDefault("gemini-3.5-flash-lite")
    String model();

    /** Temperatura de generación (baja para traducciones fieles). */
    @WithDefault("0.2")
    double temperature();

    /** Longitud máxima por defecto de la etiqueta del tique si la petición no la indica. */
    @WithDefault("40")
    int ticketMaxLength();

    /** Reintentos adicionales ante errores transitorios de Gemini (429/5xx). */
    @WithDefault("1")
    int retries();

    /** Espera base en milisegundos entre reintentos (se multiplica por el número de intento). */
    @WithDefault("750")
    long retryDelayMs();
}
