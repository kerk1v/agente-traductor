package com.kerk1v.traductor;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import jakarta.annotation.Priority;
import jakarta.enterprise.inject.Alternative;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.eclipse.microprofile.rest.client.inject.RestClient;

import com.kerk1v.traductor.gemini.GeminiClient;
import com.kerk1v.traductor.gemini.GeminiRequest;
import com.kerk1v.traductor.gemini.GeminiResponse;

/**
 * Sustituto en pruebas del cliente REST de Gemini. Programa respuestas (o errores) en orden
 * y registra las llamadas recibidas.
 */
@Alternative
@Priority(1)
@RestClient
@ApplicationScoped
public class GeminiClientFalso implements GeminiClient {

    public record Llamada(String modelo, String apiKey, GeminiRequest peticion) {
    }

    private final List<Llamada> llamadas = new ArrayList<>();
    private final Deque<Object> respuestas = new ArrayDeque<>();
    private long retardoMs = 0;

    public void reiniciar() {
        llamadas.clear();
        respuestas.clear();
        retardoMs = 0;
    }

    /** Simula una latencia de la API de Gemini en cada llamada. */
    public void retardoMs(long retardoMs) {
        this.retardoMs = retardoMs;
    }

    public void responderCon(GeminiResponse respuesta) {
        respuestas.add(respuesta);
    }

    public void responderConJson(String json) {
        respuestas.add(respuestaTexto(json));
    }

    public void responderConError(int status, String cuerpo) {
        respuestas.add(new WebApplicationException(Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .entity(cuerpo)
                .build()));
    }

    public int llamadas() {
        return llamadas.size();
    }

    public Llamada llamada(int indice) {
        return llamadas.get(indice);
    }

    @Override
    public GeminiResponse generarContenido(String modelo, String apiKey, GeminiRequest peticion) {
        llamadas.add(new Llamada(modelo, apiKey, peticion));
        if (retardoMs > 0) {
            try {
                Thread.sleep(retardoMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        Object siguiente = respuestas.poll();
        if (siguiente == null) {
            throw new IllegalStateException("GeminiClientFalso: no hay respuesta programada");
        }
        if (siguiente instanceof WebApplicationException error) {
            throw error;
        }
        return (GeminiResponse) siguiente;
    }

    public static GeminiResponse respuestaTexto(String json) {
        return respuestaConPartes(new GeminiResponse.Parte(json, null));
    }

    public static GeminiResponse respuestaConPartes(GeminiResponse.Parte... partes) {
        return new GeminiResponse(
                List.of(new GeminiResponse.Candidato(
                        new GeminiResponse.Contenido("model", List.of(partes)),
                        "STOP",
                        0)),
                new GeminiResponse.UsageMetadata(120, 180, 300),
                null,
                "gemini-3.5-flash-lite",
                "respuesta-prueba");
    }

    public static GeminiResponse sinCandidatos(String motivoBloqueo) {
        return new GeminiResponse(
                List.of(),
                null,
                new GeminiResponse.PromptFeedback(motivoBloqueo),
                "gemini-3.5-flash-lite",
                "respuesta-prueba");
    }
}
