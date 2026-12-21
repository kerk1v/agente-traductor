package com.kerk1v.traductor.servicio;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.HealthCheckResponseBuilder;
import org.eclipse.microprofile.health.Readiness;

/**
 * Readiness: el servicio solo está listo si tiene API key de Gemini configurada.
 */
@Readiness
@ApplicationScoped
public class ConfiguracionGeminiHealthCheck implements HealthCheck {

    private final GeminiConfig config;

    @Inject
    public ConfiguracionGeminiHealthCheck(GeminiConfig config) {
        this.config = config;
    }

    @Override
    public HealthCheckResponse call() {
        boolean clavePresente = config.apiKey().map(clave -> !clave.isBlank()).orElse(false);
        String modelo = GeminiTraductor.normalizarModelo(config.model());

        HealthCheckResponseBuilder respuesta = HealthCheckResponse.named("gemini-configuracion")
                .status(clavePresente)
                .withData("modelo", modelo.isBlank() ? "sin definir" : modelo);
        if (!clavePresente) {
            respuesta.withData("motivo", "Falta la variable de entorno GEMINI_API_KEY");
        }
        return respuesta.build();
    }
}
